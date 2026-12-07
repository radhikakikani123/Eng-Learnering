package com.englearn.app.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.englearn.app.content.loadDay
import com.englearn.app.ui.lesson.LessonState
import com.englearn.app.ui.lesson.LessonViewModel
import com.englearn.app.ui.lesson.SavingRecorder
import com.englearn.shared.content.Day
import com.englearn.shared.content.Exercise
import com.englearn.shared.progress.LessonScore
import com.englearn.shared.progress.answerRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Room on the computer, with a real database file. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ProgressRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val day: Day = context.assets.loadDay(1)
    private val opened = mutableListOf<ProgressDatabase>()

    private fun database() = Room.databaseBuilder(context, ProgressDatabase::class.java, "test.db")
        .allowMainThreadQueries().build().also(opened::add)

    /** A new one on the same file is what the app has after it was closed. */
    private fun repository(database: ProgressDatabase = database()) =
        ProgressRepository(database, CoroutineScope(Dispatchers.Unconfined))

    @After
    fun close() = opened.forEach { it.close() }

    private val lessonId get() = day.lessons[1].id

    private fun model(repository: ProgressRepository, saved: SavedLesson) =
        LessonViewModel(1, saved, SavingRecorder(repository, Result.success(day), 1)) { day }

    private val LessonViewModel.playing get() = state as LessonState.Playing

    private fun matchAll(model: LessonViewModel) {
        val exercise = model.playing.exercise as Exercise.Matching
        exercise.pairs.indices.forEach {
            model.tapLeft(it)
            model.tapRight(it)
        }
    }

    @Test
    fun aLessonResumesAtTheFirstUnansweredExercise() = runBlocking {
        val first = repository()
        val model = model(first, first.savedLesson(lessonId))
        matchAll(model)
        model.next()
        // Answered, but closed before Continue: it counts as answered.
        matchAll(model)
        first.snapshot(1)
        opened.single().close()

        val second = repository()
        val resumed = model(second, second.savedLesson(lessonId))
        assertEquals(2, resumed.playing.run.position)
        assertEquals(2, resumed.playing.run.score)
        assertEquals(setOf(lessonId), second.snapshot(1).started)
    }

    @Test
    fun aMissedPairIsKeptPerWordAndSurvivesLeaving() = runBlocking {
        val repository = repository()
        val model = model(repository, SavedLesson())
        val exercise = model.playing.exercise as Exercise.Matching
        model.tapLeft(0)
        model.tapRight(1)

        val again = model(repository, repository.savedLesson(lessonId))
        assertEquals(setOf(0, 1), again.playing.draft.board.missed)
        matchAll(again)
        assertEquals(false, again.playing.run.answered)
        assertEquals(emptySet<Int>(), repository.savedLesson(lessonId).missedPairs)

        val dao = opened.single().progress()
        val log = dao.answers(1)
        assertEquals(exercise.wordIds, log.map { it.wordId })
        assertEquals(listOf(false, false, true, true, true), log.map { it.correct })
        assertEquals("MATCHING", log.first().kind)
        assertEquals(WordProgress(exercise.wordIds[0], wrongCount = 1, lastWrongDay = 1), dao.word(exercise.wordIds[0]))
        assertEquals(WordProgress(exercise.wordIds[2], correctCount = 1), dao.word(exercise.wordIds[2]))
    }

    @Test
    fun theLastLessonWritesTheReviewNotes() = runBlocking {
        val repository = repository()
        day.lessons.forEachIndexed { index, lesson ->
            assertNull(repository.snapshot(1).reviewNotes)
            val exercise = lesson.playable.first()
            val rows = answerRows(exercise, correct = index > 0, missedPairs = if (index == 0) setOf(0) else emptySet())
            repository.answered(day, lesson.id, rows, index > 0, LessonScore(if (index == 0) 0 else 1, 1))
        }
        val saved = repository.snapshot(1)
        val notes = assertNotNull(saved.reviewNotes).let { saved.reviewNotes!! }
        assertEquals(7, notes.lessonsDone)
        assertEquals(85, notes.percentCorrect)
        assertTrue(notes.mistakes.isNotEmpty())
        assertEquals(day.lessons.map { it.id }.toSet(), saved.done)
    }

    @Test
    fun aRetryIsResumedUntilItIsLeft() = runBlocking {
        val repository = repository()
        val rows = answerRows(day.lessons[0].playable.first(), correct = true)
        repository.answered(day, lessonId, rows, true, LessonScore(5, 12))
        repository.restart(1, lessonId)
        assertEquals(SavedLesson(retrying = true), repository.savedLesson(lessonId))
        // While it runs, the day points back at this lesson.
        assertEquals(emptySet<String>(), repository.snapshot(1).done)

        val model = model(repository, repository.savedLesson(lessonId))
        matchAll(model)
        assertEquals(setOf(lessonId), repository.snapshot(1).started)
        model.leave()
        assertEquals(SavedLesson(), repository.savedLesson(lessonId))
        assertEquals(setOf(lessonId), repository.snapshot(1).done)
    }

    @Test
    fun timeAddsUpAndNotesStayRead() = runBlocking {
        val repository = repository()
        repository.readNotes(1)
        repository.addTime(1, 40)
        repository.addTime(1, 50)
        val saved = repository.snapshot(1)
        assertEquals(true, saved.notesRead)
        assertEquals(90L, saved.secondsSpent)
    }

    @Test
    fun aFailedWriteIsReportedAndTriedAgain() = runBlocking {
        val database = database()
        var broken = true
        val repository = ProgressRepository(database, CoroutineScope(Dispatchers.Unconfined)) {
            if (broken) error("disk full")
            database.withTransaction { it() }
        }
        repository.readNotes(1)
        assertTrue(repository.saveFailed)
        broken = false
        assertEquals(true, repository.snapshot(1).notesRead)
    }
}
