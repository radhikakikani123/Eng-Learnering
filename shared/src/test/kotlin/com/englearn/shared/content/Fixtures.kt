package com.englearn.shared.content

/** A small course that passes every rule. Each test breaks one thing in it. */
object Fixtures {
    fun words(day: Int) = (1..30).map {
        Word("d$day-w$it", "word$it", "meaning $it", "Example $it.", "word$it")
    }

    private fun choice(id: String, wordId: String) = Exercise.MultipleChoice(
        id = id, wordIds = listOf(wordId), prompt = "Pick one", options = listOf("yes", "no"), answerIndex = 0,
    )

    private fun lessons(day: Int, wordId: String) = (1..7).map {
        Lesson("d$day-l$it", Block.PRACTICE, listOf(choice("d$day-l$it-e1", wordId)))
    }

    private val notes = LessonNotes("Say hello", GrammarRule("to be", "I am, you are.", listOf("I am Sam.")))

    fun contentDay(day: Int = 1) = Day(day, notes, words(day), lessons(day, "d$day-w1"))

    /** Quizzes a Day 1 word, so it is only valid next to Day 1. */
    fun reviewDay() = Day(7, LessonNotes("Review"), emptyList(), lessons(7, "d1-w1"))

    fun course() = Course(listOf(contentDay(), reviewDay()))
}
