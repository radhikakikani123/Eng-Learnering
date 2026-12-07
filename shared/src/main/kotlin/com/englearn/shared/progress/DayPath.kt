package com.englearn.shared.progress

import com.englearn.shared.content.Block
import com.englearn.shared.content.Lesson

/** What the learner does next on a day: notes, then each lesson, then review notes. */
sealed interface DayStep {
    data object ReadNotes : DayStep
    data class PlayLesson(val index: Int) : DayStep
    data object Complete : DayStep
}

/** Follows from what is saved, so the day cannot get into an impossible state. */
fun nextStep(notesRead: Boolean, lessons: List<Lesson>, done: Set<String>): DayStep {
    val next = lessons.indexOfFirst { it.id !in done }
    return when {
        next < 0 -> DayStep.Complete
        !notesRead -> DayStep.ReadNotes
        else -> DayStep.PlayLesson(next)
    }
}

/** The design's time budget for each block. An estimate only: nothing is timed. */
private val Block.minutes
    get() = when (this) {
        Block.WARMUP -> 10
        Block.NEW -> 30
        Block.PRACTICE -> 30
        Block.SKILL -> 15
        Block.QUIZ -> 5
    }

fun minutesLeft(lessons: List<Lesson>, done: Set<String>): Int {
    val perBlock = lessons.groupingBy { it.block }.eachCount()
    return lessons.filterNot { it.id in done }.sumOf { it.block.minutes / perBlock.getValue(it.block) }
}
