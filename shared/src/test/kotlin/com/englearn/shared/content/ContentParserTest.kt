package com.englearn.shared.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentParserTest {

    private fun day(exercise: String, number: Int = 7) = """
        {"day": $number, "notes": {"goal": "Review"},
         "lessons": [{"id": "l1", "block": "QUIZ", "exercises": [$exercise]}]}
    """

    private val typing = """{"type": "typing", "id": "e1", "wordIds": [], "prompt": "Say hi", "acceptedAnswers": ["hi"]}"""

    private fun parse(exercise: String) =
        ContentParser.parseDay("day07.json", day(exercise)).lessons.single().exercises.single()

    private fun assertRejected(exercise: String, fragment: String) {
        val error = assertThrows(ContentException::class.java) { parse(exercise) }
        assertTrue(error.message, "day07.json" in error.message!! && fragment in error.message!!)
    }

    @Test
    fun readsEveryExerciseType() {
        val samples = mapOf(
            Exercise.MultipleChoice::class to
                """{"type": "multipleChoice", "id": "a", "wordIds": [], "prompt": "p", "options": ["x", "y"], "answerIndex": 1}""",
            Exercise.Matching::class to
                """{"type": "matching", "id": "b", "wordIds": [], "pairs": [{"left": "x", "right": "y"}]}""",
            Exercise.Tap::class to
                """{"type": "tap", "id": "c", "wordIds": [], "prompt": "p", "tiles": ["x"], "correctOrder": ["x"]}""",
            Exercise.Typing::class to typing,
            Exercise.Speaking::class to
                """{"type": "speaking", "id": "d", "wordIds": [], "targetText": "hi"}""",
            Exercise.ModelAnswerCard::class to
                """{"type": "modelAnswer", "id": "e", "wordIds": [], "prompt": "p", "modelAnswer": "m"}""",
        )
        samples.forEach { (type, json) -> assertEquals(type, parse(json)::class) }
    }

    @Test
    fun typingWithoutPromptIsRejected() = assertRejected(
        """{"type": "typing", "id": "e1", "wordIds": [], "acceptedAnswers": ["hi"]}""", "prompt",
    )

    @Test
    fun tapWithoutPromptIsRejected() = assertRejected(
        """{"type": "tap", "id": "e1", "wordIds": [], "tiles": ["x"], "correctOrder": ["x"]}""", "prompt",
    )

    @Test
    fun missingWordIdsIsRejected() = assertRejected(
        """{"type": "speaking", "id": "e1", "targetText": "hi"}""", "wordIds",
    )

    @Test
    fun misspelledFieldIsRejected() = assertRejected(
        typing.replace("\"prompt\"", "\"audiotext\": \"hi\", \"prompt\""), "audiotext",
    )

    @Test
    fun unknownTypeIsRejected() = assertRejected(typing.replace("\"typing\"", "\"essay\""), "essay")

    @Test
    fun badFileNameIsReported() {
        val errors = ContentValidator.validateFiles(mapOf("day7.json" to day(typing)))
        assertTrue(errors.toString(), errors.single().contains("day01.json"))
    }

    @Test
    fun fileNameMustMatchDay() {
        val errors = ContentValidator.validateFiles(mapOf("day14.json" to day(typing)))
        assertTrue(errors.toString(), errors.any { "file holds day 7" in it })
    }

    @Test
    fun brokenJsonIsReportedWithFileName() {
        val errors = ContentValidator.validateFiles(mapOf("day01.json" to "{"))
        assertTrue(errors.toString(), errors.single().startsWith("day01.json:"))
    }
}
