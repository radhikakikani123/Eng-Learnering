package com.englearn.shared.lesson

import com.englearn.shared.content.Exercise

/**
 * One attempt at a lesson. A missed exercise comes back once at the end.
 * The score counts first tries only; the repeat is practice.
 */
data class LessonRun(
    val exercises: List<Exercise>,
    val queue: List<Exercise> = exercises,
    val position: Int = 0,
    /** Whether the current exercise was answered right, or null before an answer. */
    val answered: Boolean? = null,
    val score: Int = 0,
) {
    init {
        require(exercises.isNotEmpty()) { "a lesson needs exercises" }
    }

    val finished get() = position >= queue.size
    val current get() = queue[position]
    val total get() = exercises.size
    val isRepeat get() = position >= exercises.size
    val passed get() = score * 100 >= total * PASS_PERCENT

    fun answer(correct: Boolean): LessonRun {
        if (finished || answered != null) return this
        return copy(
            answered = correct,
            score = score + if (correct && !isRepeat) 1 else 0,
            queue = if (!correct && !isRepeat) queue + current else queue,
        )
    }

    /** Moves on. Does nothing until the current exercise is answered. */
    fun advance(): LessonRun = if (answered == null) this else copy(position = position + 1, answered = null)

    companion object {
        const val PASS_PERCENT = 80

        /** Rebuilds an attempt from its saved answers, '1' right and '0' wrong. */
        fun replay(exercises: List<Exercise>, answers: String): LessonRun =
            answers.fold(LessonRun(exercises)) { run, mark -> run.answer(mark == '1').advance() }
    }
}
