package com.englearn.app.ui.lesson

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.englearn.app.data.SavedLesson
import com.englearn.shared.Heard
import com.englearn.shared.content.ContentException
import com.englearn.shared.content.Day
import com.englearn.shared.content.Exercise
import com.englearn.shared.lesson.AnswerChecker
import com.englearn.shared.lesson.LessonRun
import com.englearn.shared.lesson.MatchBoard
import com.englearn.shared.lesson.SpeechMatch
import com.englearn.shared.progress.LessonScore
import com.englearn.shared.progress.answerRows
import java.io.IOException

/** What the learner has entered for the current exercise, not yet moved past. */
data class Draft(
    val selected: Int? = null,
    /** Indexes into the tiles, in the order tapped. */
    val tiles: List<Int> = emptyList(),
    val typed: String = "",
    val board: MatchBoard = MatchBoard(),
    val speech: SpeechTry = SpeechTry(),
)

/** The latest go at saying a sentence. */
data class SpeechTry(
    val listening: Boolean = false,
    val heard: String? = null,
    val percent: Int? = null,
    val problem: String? = null,
)

sealed interface LessonState {
    data class Failed(val message: String) : LessonState

    data class Playing(val run: LessonRun, val draft: Draft = Draft()) : LessonState {
        val exercise get() = run.current

        val canCheck
            get() = when (val e = exercise) {
                is Exercise.MultipleChoice -> draft.selected != null
                is Exercise.Tap -> draft.tiles.isNotEmpty()
                is Exercise.Typing -> AnswerChecker.normalize(draft.typed).isNotEmpty()
                is Exercise.Matching -> draft.board.matched.size == e.pairs.size
                // A scored try can be left behind, even a low one.
                is Exercise.Speaking -> draft.speech.percent != null
                is Exercise.ModelAnswerCard -> false
            }
    }

    data class Finished(val score: Int, val total: Int, val passed: Boolean) : LessonState
}

/** Runs one lesson of one day, picking up a saved attempt where it stopped. */
class LessonViewModel(
    lessonIndex: Int,
    saved: SavedLesson = SavedLesson(),
    private val recorder: LessonRecorder = LessonRecorder.None,
    loadDay: () -> Day,
) : ViewModel() {
    private var exercises: List<Exercise> = emptyList()

    /** In a "Try again", which is dropped if the learner leaves it. */
    var retrying = saved.retrying
        private set

    var state: LessonState by mutableStateOf(load(lessonIndex, saved, loadDay))
        private set

    fun select(option: Int) = edit { it.copy(selected = option) }

    fun addTile(tile: Int) = edit { if (tile in it.tiles) it else it.copy(tiles = it.tiles + tile) }

    fun removeTile(tile: Int) = edit { it.copy(tiles = it.tiles - tile) }

    fun type(text: String) = edit { it.copy(typed = text) }

    fun tapLeft(pair: Int) = match { it.tapLeft(pair) }

    fun tapRight(pair: Int) = match { it.tapRight(pair) }

    /** The microphone opened. Returns where, so a late result cannot land elsewhere. */
    fun listening(): Int? {
        speak { SpeechTry(listening = true) }
        return (state as? LessonState.Playing)?.takeIf { it.draft.speech.listening }?.run?.position
    }

    fun stoppedListening() = speak { it.copy(listening = false) }

    fun heard(position: Int, heard: Heard) = playing {
        val exercise = it.exercise as? Exercise.Speaking
        if (exercise == null || it.run.position != position || it.run.answered != null) return@playing it
        val speech = when (heard) {
            is Heard.Words -> {
                val best = heard.guesses.maxBy { guess -> SpeechMatch.percent(exercise.targetText, guess) }
                SpeechTry(heard = best, percent = SpeechMatch.percent(exercise.targetText, best))
            }
            Heard.Silence -> SpeechTry(problem = "We did not hear you. Try again.")
            Heard.NoConnection -> SpeechTry(problem = "The speech check cannot connect. Try again, or tap \"I said it\".")
            Heard.Failed -> SpeechTry(problem = "Listening did not work. Try again, or tap \"I said it\".")
            Heard.Unavailable -> SpeechTry()
        }
        val passed = (speech.percent ?: 0) >= SpeechMatch.PASS_PERCENT
        val tried = it.copy(draft = it.draft.copy(speech = speech))
        if (passed) answer(tried, true) else tried
    }

    /** The self-rating fallback. */
    fun saidIt() = playing {
        if (it.exercise !is Exercise.Speaking) it
        else answer(it.copy(draft = it.draft.copy(speech = it.draft.speech.copy(listening = false))), true)
    }

    fun check() = playing {
        val draft = it.draft
        val correct = when (val e = it.exercise) {
            is Exercise.MultipleChoice -> draft.selected == e.answerIndex
            is Exercise.Tap -> draft.tiles.map(e.tiles::get) == e.correctOrder
            is Exercise.Typing -> AnswerChecker.isTypedCorrect(draft.typed, e.acceptedAnswers)
            // Matching marks itself when the last pair locks.
            is Exercise.Matching, is Exercise.Speaking, is Exercise.ModelAnswerCard -> return@playing it
        }
        if (it.canCheck) answer(it, correct) else it
    }

    fun next() = playing {
        // Moving on from a low speaking score is what makes it a miss.
        val leftBehind = it.exercise is Exercise.Speaking && it.run.answered == null && it.canCheck
        val run = (if (leftBehind) answer(it, false).run else it.run).advance()
        when {
            run === it.run -> it
            else -> stateFor(run)
        }
    }

    fun retry() {
        if (state !is LessonState.Finished) return
        recorder.restarted()
        retrying = true
        state = LessonState.Playing(LessonRun(exercises))
    }

    /** The learner chose to leave. */
    fun leave() {
        if (retrying) recorder.retryGivenUp()
    }

    /** Changes the draft, which is frozen once the answer is checked. */
    private fun edit(change: (Draft) -> Draft) =
        playing { if (it.run.answered != null) it else it.copy(draft = change(it.draft)) }

    private fun speak(change: (SpeechTry) -> SpeechTry) = edit { it.copy(speech = change(it.speech)) }

    private fun match(change: (MatchBoard) -> MatchBoard) = playing {
        val matching = it.exercise as? Exercise.Matching
        if (matching == null || it.run.answered != null) return@playing it
        val board = change(it.draft.board)
        val matched = it.copy(draft = it.draft.copy(board = board))
        // Right only if no wrong pair was tried on the way.
        if (board.matched.size == matching.pairs.size) return@playing answer(matched, board.mistakes == 0)
        // Saved at once, so leaving does not wipe a miss.
        if (board.missed != it.draft.board.missed) recorder.pairsMissed(board.missed)
        matched
    }

    /** Marks the exercise on screen and saves the answer. */
    private fun answer(playing: LessonState.Playing, correct: Boolean): LessonState.Playing {
        val run = playing.run.answer(correct)
        if (run === playing.run) return playing
        val draft = playing.draft
        val given = when (val e = playing.exercise) {
            is Exercise.MultipleChoice -> draft.selected?.let(e.options::get).orEmpty()
            is Exercise.Tap -> draft.tiles.joinToString(" ", transform = e.tiles::get)
            is Exercise.Typing -> draft.typed.trim()
            is Exercise.Speaking -> draft.speech.heard.orEmpty()
            is Exercise.Matching, is Exercise.ModelAnswerCard -> ""
        }
        recorder.answered(
            rows = answerRows(playing.exercise, correct, given, draft.board.missed, run.isRepeat),
            correct = correct,
            result = if (run.position == run.queue.lastIndex) LessonScore(run.score, run.total) else null,
        )
        return playing.copy(run = run)
    }

    private fun stateFor(run: LessonRun, missedPairs: Set<Int> = emptySet()): LessonState =
        if (run.finished) {
            LessonState.Finished(run.score, run.total, run.passed)
        } else {
            val board = MatchBoard(mistakes = missedPairs.size, missed = missedPairs)
            LessonState.Playing(run, Draft(board = board))
        }

    private fun playing(change: (LessonState.Playing) -> LessonState) {
        val current = state as? LessonState.Playing ?: return
        state = change(current)
    }

    private fun load(lessonIndex: Int, saved: SavedLesson, loadDay: () -> Day): LessonState {
        val day = try {
            loadDay()
        } catch (e: IOException) {
            return LessonState.Failed("The lesson file is missing. ${e.message}")
        } catch (e: ContentException) {
            return LessonState.Failed("The lesson file is broken. ${e.message}")
        }
        exercises = day.lessons.getOrNull(lessonIndex)?.playable.orEmpty()
        return if (exercises.isEmpty()) {
            LessonState.Failed("This lesson cannot be played yet.")
        } else {
            stateFor(LessonRun.replay(exercises, saved.answers), saved.missedPairs)
        }
    }
}
