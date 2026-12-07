package com.englearn.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CourseInfoTest {
    @Test
    fun reviewDaysAreEverySeventhDay() {
        val reviewDays = (1..CourseInfo.TOTAL_DAYS).filter(CourseInfo::isReviewDay)
        assertEquals(listOf(7, 14, 21, 28, 35, 42), reviewDays)
    }

    @Test
    fun daysOutsideTheCourseAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { CourseInfo.isReviewDay(0) }
        assertThrows(IllegalArgumentException::class.java) { CourseInfo.isReviewDay(46) }
    }
}
