package com.englearn.app.ui.lesson

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.englearn.shared.content.ContentException
import com.englearn.shared.content.Day
import com.englearn.shared.content.Exercise
import java.io.IOException

sealed interface LessonState {
    data class Failed(val message: String) : LessonState

    data class Asking(
        val exercises: List<Exercise.MultipleChoice>,
        val index: Int = 0,
        val selected: Int? = null,
        val checked: Boolean = false,
        val correctCount: Int = 0,
    ) : LessonState {
        val exercise get() = exercises[index]
        val isCorrect get() = selected == exercise.answerIndex
    }

    data class Finished(val correct: Int, val total: Int) : LessonState
}

/**
 * Steps through a lesson made only of Multiple Choice items.
 * The lesson runner (re-queue, pass mark, other types) replaces this stepping.
 */
class ChoiceLessonViewModel(lessonIndex: Int, loadDay: () -> Day) : ViewModel() {
    var state: LessonState by mutableStateOf(load(lessonIndex, loadDay))
        private set

    fun select(option: Int) = asking { if (it.checked) it else it.copy(selected = option) }

    fun check() = asking {
        if (it.checked || it.selected == null) {
            it
        } else {
            it.copy(checked = true, correctCount = it.correctCount + if (it.isCorrect) 1 else 0)
        }
    }

    fun next() = asking {
        when {
            !it.checked -> it
            it.index == it.exercises.lastIndex -> LessonState.Finished(it.correctCount, it.exercises.size)
            else -> it.copy(index = it.index + 1, selected = null, checked = false)
        }
    }

    private fun asking(change: (LessonState.Asking) -> LessonState) {
        val current = state as? LessonState.Asking ?: return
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
        val all = day.lessons.getOrNull(lessonIndex)?.exercises.orEmpty()
        val choices = all.filterIsInstance<Exercise.MultipleChoice>()
        return if (choices.isEmpty() || choices.size != all.size) {
            LessonState.Failed("This lesson cannot be played yet.")
        } else {
            LessonState.Asking(choices)
        }
    }
}
