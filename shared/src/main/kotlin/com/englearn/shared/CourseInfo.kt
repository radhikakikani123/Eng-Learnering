package com.englearn.shared

/** Fixed facts about the course path. */
object CourseInfo {
    const val TOTAL_DAYS = 45

    /** Days that are playable in this build. */
    const val BUILT_DAYS = 7

    private const val REVIEW_EVERY = 7

    /** Days 7, 14, 21, 28, 35 and 42 teach no new words. */
    fun isReviewDay(day: Int): Boolean {
        require(day in 1..TOTAL_DAYS) { "day must be in 1..$TOTAL_DAYS, was $day" }
        return day % REVIEW_EVERY == 0
    }
}
