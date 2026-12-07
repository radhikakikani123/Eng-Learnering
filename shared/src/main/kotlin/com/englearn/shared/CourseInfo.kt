package com.englearn.shared

/** Fixed facts about the course path. */
object CourseInfo {
    const val TOTAL_DAYS = 45

    /** Days that are playable in this build. */
    const val BUILT_DAYS = 7

    private const val REVIEW_EVERY = 7

    /** The stage a day belongs to, as the day screen names it. */
    fun stageOf(day: Int): String = when {
        day <= 7 -> "Stage 1 · Foundations"
        day <= 15 -> "Stage 2 · Daily life"
        day <= 24 -> "Stage 3 · Connected English"
        day <= 34 -> "Stage 4 · Fluent expression"
        else -> "Stage 5 · IELTS-level skills"
    }

    /** Days 7, 14, 21, 28, 35 and 42 teach no new words. */
    fun isReviewDay(day: Int): Boolean {
        require(day in 1..TOTAL_DAYS) { "day must be in 1..$TOTAL_DAYS, was $day" }
        return day % REVIEW_EVERY == 0
    }
}
