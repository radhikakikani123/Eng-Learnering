package com.englearn.app.ui.lesson

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.englearn.shared.content.ContentException
import com.englearn.shared.content.Day
import com.englearn.shared.content.Exercise
import com.englearn.shared.lesson.AnswerChecker
import com.englearn.shared.lesson.LessonRun
import com.englearn.shared.lesson.MatchBoard
import java.io.IOException

/** What the learner has entered for the current exercise, not yet moved past. */
data class Draft(
    val selected: Int? = null,
    /** Indexes into the tiles, in the order tapped. */
    val tiles: List<Int> = emptyList(),
    val typed: String = "",
    val board: MatchBoard = MatchBoard(),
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
                is Exercise.Speaking, is Exercise.ModelAnswerCard -> false
            }
    }

    data class Finished(val score: Int, val total: Int, val passed: Boolean) : LessonState
}

/** Runs one lesson of one day. */
class LessonViewModel(lessonIndex: Int, loadDay: () -> Day) : ViewModel() {
    private var exercises: List<Exercise> = emptyList()

    var state: LessonState by mutableStateOf(load(lessonIndex, loadDay))
        private set

    fun select(option: Int) = edit { it.copy(selected = option) }

    fun addTile(tile: Int) = edit { if (tile in it.tiles) it else it.copy(tiles = it.tiles + tile) }

    fun removeTile(tile: Int) = edit { it.copy(tiles = it.tiles - tile) }

    fun type(text: String) = edit { it.copy(typed = text) }

    fun tapLeft(pair: Int) = match { it.tapLeft(pair) }

    fun tapRight(pair: Int) = match { it.tapRight(pair) }

    fun check() = playing {
        val draft = it.draft
        val correct = when (val e = it.exercise) {
            is Exercise.MultipleChoice -> draft.selected == e.answerIndex
            is Exercise.Tap -> draft.tiles.map(e.tiles::get) == e.correctOrder
            is Exercise.Typing -> AnswerChecker.isTypedCorrect(draft.typed, e.acceptedAnswers)
            // Matching marks itself when the last pair locks.
            is Exercise.Matching, is Exercise.Speaking, is Exercise.ModelAnswerCard -> return@playing it
        }
        if (it.canCheck) it.copy(run = it.run.answer(correct)) else it
    }

    fun next() = playing {
        val run = it.run.advance()
        when {
            run === it.run -> it
            run.finished -> LessonState.Finished(run.score, run.total, run.passed)
            else -> LessonState.Playing(run)
        }
    }

    fun retry() {
        if (state is LessonState.Finished) state = LessonState.Playing(LessonRun(exercises))
    }

    /** Changes the draft, which is frozen once the answer is checked. */
    private fun edit(change: (Draft) -> Draft) =
        playing { if (it.run.answered != null) it else it.copy(draft = change(it.draft)) }

    private fun match(change: (MatchBoard) -> MatchBoard) = playing {
        val matching = it.exercise as? Exercise.Matching
        if (matching == null || it.run.answered != null) return@playing it
        val board = change(it.draft.board)
        val done = board.matched.size == matching.pairs.size
        it.copy(
            draft = it.draft.copy(board = board),
            // Right only if no wrong pair was tried on the way.
            run = if (done) it.run.answer(board.mistakes == 0) else it.run,
        )
    }

    private fun playing(change: (LessonState.Playing) -> LessonState) {
        val current = state as? LessonState.Playing ?: return
        state = change(current)
    }

    private fun load(lessonIndex: Int, loadDay: () -> Day): LessonState {
        val day = try {
            loadDay()
        } catch (e: IOException) {
            return LessonState.Failed("The lesson file is missing. ${e.message}")
        } catch (e: ContentException) {
            return LessonState.Failed("The lesson file is broken. ${e.message}")
        }
        // Speaking and the writing card have no screen yet, so they are left out.
        exercises = day.lessons.getOrNull(lessonIndex)?.exercises.orEmpty()
            .filterNot { it is Exercise.Speaking || it is Exercise.ModelAnswerCard }
        return if (exercises.isEmpty()) {
            LessonState.Failed("This lesson cannot be played yet.")
        } else {
            LessonState.Playing(LessonRun(exercises))
        }
    }
}
