package com.englearn.shared.lesson

import com.englearn.shared.content.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonRunTest {
    private fun lesson(size: Int) = LessonRun((1..size).map { Exercise.Speaking("e$it", emptyList(), "hi") })

    private fun LessonRun.play(vararg answers: Boolean) =
        answers.fold(this) { run, correct -> run.answer(correct).advance() }

    @Test
    fun allRightFinishes() {
        val run = lesson(3).play(true, true, true)
        assertTrue(run.finished)
        assertEquals(3, run.score)
        assertTrue(run.passed)
    }

    @Test
    fun aMissComesBackOnceAtTheEnd() {
        var run = lesson(3).play(false, true, true)
        assertFalse(run.finished)
        assertTrue(run.isRepeat)
        assertEquals("e1", run.current.id)
        // Missing the repeat does not queue it again.
        run = run.play(false)
        assertTrue(run.finished)
        assertEquals(4, run.queue.size)
    }

    @Test
    fun theRepeatDoesNotRaiseTheScore() {
        val run = lesson(2).play(false, true, true)
        assertEquals(1, run.score)
        assertEquals(2, run.total)
    }

    @Test
    fun aMissedLastItemRepeatsStraightAway() {
        val run = lesson(2).play(true, false)
        assertEquals("e2", run.current.id)
        assertNull(run.answered)
    }

    @Test
    fun eightyPercentPasses() {
        assertTrue(lesson(5).play(true, true, true, true, false, false).passed)
        assertTrue(lesson(10).play(*BooleanArray(8) { true }, false, false, true, true).passed)
        // 9 of 12 is 75%; 10 of 12 is 83%.
        assertFalse(lesson(12).play(*BooleanArray(9) { true }, false, false, false).passed)
        assertTrue(lesson(12).play(*BooleanArray(10) { true }, false, false).passed)
    }

    @Test
    fun cannotSkipOrAnswerTwice() {
        val start = lesson(2)
        assertEquals(start, start.advance())
        val answered = start.answer(false)
        assertEquals(answered, answered.answer(true))
    }

    @Test
    fun anEmptyLessonIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { LessonRun(emptyList()) }
    }
}
