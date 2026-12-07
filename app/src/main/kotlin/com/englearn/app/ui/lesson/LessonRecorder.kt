package com.englearn.app.ui.lesson

import com.englearn.app.data.ProgressRepository
import com.englearn.shared.content.Day
import com.englearn.shared.progress.AnswerRow
import com.englearn.shared.progress.LessonScore

/** Where a lesson sends what happens in it. */
interface LessonRecorder {
    /** [result] is given with the answer that ends the lesson. */
    fun answered(rows: List<AnswerRow>, correct: Boolean, result: LessonScore?) {}

    fun pairsMissed(pairs: Set<Int>) {}

    fun restarted() {}

    fun retryGivenUp() {}

    /** Keeps nothing. */
    object None : LessonRecorder
}

class SavingRecorder(
    private val progress: ProgressRepository,
    private val content: Result<Day>,
    private val lessonIndex: Int,
) : LessonRecorder {
    // Only a lesson that loaded can be answered, so the content is there.
    private val day get() = content.getOrThrow()
    private val lessonId get() = day.lessons[lessonIndex].id

    override fun answered(rows: List<AnswerRow>, correct: Boolean, result: LessonScore?) {
        progress.answered(day, lessonId, rows, correct, result)
    }

    override fun pairsMissed(pairs: Set<Int>) {
        progress.pairsMissed(day.day, lessonId, pairs)
    }

    override fun restarted() {
        progress.restart(day.day, lessonId)
    }

    override fun retryGivenUp() {
        progress.giveUpRetry(day.day, lessonId)
    }
}
