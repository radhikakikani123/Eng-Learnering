package com.englearn.shared.lesson

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechMatchTest {
    private fun check(expected: Int, target: String, heard: String) =
        assertEquals("$target / $heard", expected, SpeechMatch.percent(target, heard))

    @Test
    fun capitalsAndMarksDoNotMatter() = check(100, "Hello, I am Sam.", "hello i am sam")

    @Test
    fun shortAndLongFormsAreTheSame() {
        check(100, "I am from India.", "I'm from India")
        check(100, "What is your name?", "what’s your name")
    }

    @Test
    fun eachMissingWordLowersTheScore() {
        check(75, "What is your name?", "what is your game")
        check(80, "I am not from India", "I am from India")
        check(0, "Nice to meet you.", "banana")
        check(0, "Nice to meet you.", "")
    }

    @Test
    fun orderMatters() = check(50, "you are", "are you")

    @Test
    fun extraWordsAreForgiven() = check(100, "She is my friend.", "um she is my best friend")
}
