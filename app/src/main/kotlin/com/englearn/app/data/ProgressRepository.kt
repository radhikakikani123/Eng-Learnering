package com.englearn.app.data

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.withTransaction
import com.englearn.shared.content.Day
import com.englearn.shared.progress.AnswerRow
import com.englearn.shared.progress.ExerciseKind
import com.englearn.shared.progress.LessonScore
import com.englearn.shared.progress.ReviewNotes
import com.englearn.shared.progress.ReviewNotesBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/** What the screens need to know about one day. */
data class DaySnapshot(
    val notesRead: Boolean = false,
    val done: Set<String> = emptySet(),
    /** Lessons with at least one saved answer. */
    val started: Set<String> = emptySet(),
    val secondsSpent: Long = 0,
    val reviewNotes: ReviewNotes? = null,
)

/** Where an unfinished attempt stands. */
data class SavedLesson(
    val answers: String = "",
    val missedPairs: Set<Int> = emptySet(),
    val retrying: Boolean = false,
)

/**
 * Saves progress. Writes run one at a time in the order asked for. A failed
 * write stays in memory and is tried again before the next write or read.
 */
class ProgressRepository(
    private val database: ProgressDatabase,
    private val scope: CoroutineScope = MainScope(),
    private val inTransaction: suspend (suspend () -> Unit) -> Unit = { database.withTransaction { it() } },
) {
    private val dao = database.progress()
    private val mutex = Mutex()
    private val pending = ArrayDeque<suspend () -> Unit>()

    /** Set on the first failed write, so the learner is told once. */
    var saveFailed by mutableStateOf(false)
        private set

    fun day(day: Int): Flow<DaySnapshot> =
        combine(dao.dayFlow(day), dao.lessonsFlow(day), ::snapshot).catch {
            Log.e(TAG, "Cannot read progress", it)
            emit(DaySnapshot())
        }

    suspend fun snapshot(day: Int): DaySnapshot = read(DaySnapshot()) { snapshot(dao.day(day), dao.lessons(day)) }

    suspend fun savedLesson(lessonId: String): SavedLesson = read(SavedLesson()) {
        val saved = dao.lesson(lessonId)
        SavedLesson(
            answers = saved?.runAnswers.orEmpty(),
            missedPairs = saved?.missedPairs.orEmpty().split(',').mapNotNull(String::toIntOrNull).toSet(),
            retrying = saved?.retrying == true,
        )
    }

    fun readNotes(day: Int) = write {
        dao.save((dao.day(day) ?: DayProgress(day)).copy(notesRead = true))
    }

    fun addTime(day: Int, seconds: Long) {
        if (seconds <= 0) return
        write {
            val saved = dao.day(day) ?: DayProgress(day)
            dao.save(saved.copy(secondsSpent = saved.secondsSpent + seconds))
        }
    }

    /** [result] is given with the answer that ends the lesson. */
    fun answered(day: Day, lessonId: String, rows: List<AnswerRow>, correct: Boolean, result: LessonScore?) = write {
        dao.log(rows.map { it.toLog(day.day, lessonId) })
        for (row in rows.filter { it.wordId.isNotEmpty() }) {
            val word = dao.word(row.wordId) ?: WordProgress(row.wordId)
            dao.save(
                if (row.correct) word.copy(correctCount = word.correctCount + 1)
                else word.copy(wrongCount = word.wrongCount + 1, lastWrongDay = day.day),
            )
        }
        var lesson = lesson(day.day, lessonId)
        lesson = lesson.copy(runAnswers = lesson.runAnswers + if (correct) '1' else '0', missedPairs = "")
        if (result != null) {
            lesson = lesson.copy(
                done = true,
                retrying = false,
                bestScore = maxOf(lesson.bestScore, result.score),
                total = result.total,
                attempts = lesson.attempts + 1,
            )
        }
        dao.save(lesson)
        if (result != null) completeDayIfDone(day)
    }

    fun pairsMissed(day: Int, lessonId: String, pairs: Set<Int>) = write {
        dao.save(lesson(day, lessonId).copy(missedPairs = pairs.joinToString(",")))
    }

    /** Starts a fresh attempt. The best score and the answer log are kept. */
    fun restart(day: Int, lessonId: String) = write {
        dao.save(lesson(day, lessonId).copy(runAnswers = "", missedPairs = "", retrying = true))
    }

    /** Drops an unfinished "Try again", so leaving one never holds the learner back. */
    fun giveUpRetry(day: Int, lessonId: String) = write {
        dao.save(lesson(day, lessonId).copy(runAnswers = "", missedPairs = "", retrying = false))
    }

    private suspend fun lesson(day: Int, lessonId: String) = dao.lesson(lessonId) ?: LessonProgress(lessonId, day)

    private suspend fun completeDayIfDone(day: Day) {
        val done = dao.lessons(day.day).filter { it.done }.associateBy { it.lessonId }
        val playable = day.lessons.filter { it.playable.isNotEmpty() }
        if (!playable.all { it.id in done }) return
        val notes = ReviewNotesBuilder.build(
            day = day,
            answers = dao.answers(day.day).map { it.toRow() },
            scores = playable.map { done.getValue(it.id) }.map { LessonScore(it.bestScore, it.total) },
        )
        val saved = dao.day(day.day) ?: DayProgress(day.day)
        dao.save(
            saved.copy(
                completedAt = saved.completedAt ?: System.currentTimeMillis(),
                reviewNotes = Json.encodeToString(ReviewNotes.serializer(), notes),
            ),
        )
    }

    private fun snapshot(day: DayProgress?, lessons: List<LessonProgress>) = DaySnapshot(
        notesRead = day?.notesRead == true,
        // A lesson being tried again is where the learner is.
        done = lessons.filter { it.done && !it.retrying }.map { it.lessonId }.toSet(),
        started = lessons.filter { it.runAnswers.isNotEmpty() }.map { it.lessonId }.toSet(),
        secondsSpent = day?.secondsSpent ?: 0,
        // Notes that cannot be read are treated as missing, not as a crash.
        reviewNotes = day?.reviewNotes?.let {
            runCatching { Json.decodeFromString(ReviewNotes.serializer(), it) }.getOrNull()
        },
    )

    private fun write(change: suspend () -> Unit) {
        synchronized(pending) { pending.addLast(change) }
        scope.launch { mutex.withLock { flush() } }
    }

    private suspend fun flush() {
        while (true) {
            val next = synchronized(pending) { pending.firstOrNull() } ?: return
            try {
                inTransaction(next)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cannot save progress", e)
                saveFailed = true
                return
            }
            synchronized(pending) { pending.removeFirst() }
        }
    }

    /** Waits for earlier writes, so a read sees them. */
    private suspend fun <T> read(fallback: T, block: suspend () -> T): T = mutex.withLock {
        flush()
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cannot read progress", e)
            fallback
        }
    }

    private fun AnswerRow.toLog(day: Int, lessonId: String) = AnswerLog(
        dayShown = day, lessonId = lessonId, exerciseId = exerciseId, wordId = wordId,
        correct = correct, kind = kind.name, pair = pair, given = given, isRepeat = isRepeat,
    )

    private fun AnswerLog.toRow() =
        AnswerRow(exerciseId, wordId, correct, ExerciseKind.valueOf(kind), pair, given, isRepeat)

    private companion object {
        const val TAG = "Progress"
    }
}
