package com.englearn.shared.lesson

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerCheckerTest {
    private fun right(typed: String, vararg accepted: String) =
        assertTrue(typed, AnswerChecker.isTypedCorrect(typed, accepted.toList()))

    private fun wrong(typed: String, vararg accepted: String) =
        assertFalse(typed, AnswerChecker.isTypedCorrect(typed, accepted.toList()))

    @Test
    fun capitalsAndSpacesDoNotMatter() = right("  my  NAME is sam ", "My name is Sam")

    @Test
    fun endMarksDoNotMatter() {
        right("My name is Sam.", "My name is Sam")
        right("where are you from?", "Where are you from")
        right("Hi!", "hi")
        right("Nice to meet you", "Nice to meet you.")
    }

    @Test
    fun commasDoNotMatter() {
        right("Yes I am", "Yes, I am.")
        right("Hello,I am Sam", "Hello, I am Sam")
    }

    @Test
    fun apostrophesCount() {
        wrong("Im Riya", "I'm Riya")
        right("I'm Riya", "I'm Riya")
        right("I’m Riya", "I'm Riya")
    }

    @Test
    fun shortFormsCountOnlyWhereListed() {
        wrong("I'm Riya", "I am Riya")
        right("She's my friend", "She is my friend", "She's my friend")
    }

    @Test
    fun otherWordsAreWrong() {
        wrong("My name is Ria", "My name is Riya")
        wrong("mynameis Sam", "My name is Sam")
        wrong("good by", "good bye")
    }

    @Test
    fun nothingTypedIsWrong() {
        wrong("", "hi")
        wrong(" . ", "hi")
    }
}
