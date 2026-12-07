package com.englearn.shared.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentValidatorTest {

    private val day1 = Fixtures.contentDay()

    private fun assertError(fragment: String, vararg days: Day) {
        val errors = ContentValidator.validate(Course(days.toList()))
        assertTrue("expected '$fragment' in $errors", errors.any { fragment in it })
    }

    /** Day 1 with its first exercise replaced. */
    private fun dayWith(exercise: Exercise): Day {
        val first = day1.lessons.first().copy(exercises = listOf(exercise))
        return day1.copy(lessons = listOf(first) + day1.lessons.drop(1))
    }

    private val choice = Exercise.MultipleChoice("x", emptyList(), "Pick", listOf("a", "b"), 0)
    private val tap = Exercise.Tap("x", emptyList(), "Build", listOf("I", "am", "Sam"), listOf("I", "am", "Sam"))
    private val typing = Exercise.Typing("x", emptyList(), "Type", listOf("hello"))
    private val matching = Exercise.Matching("x", emptyList(), listOf(MatchPair("a", "1"), MatchPair("b", "2")))

    @Test
    fun validCoursePasses() {
        assertEquals(emptyList<String>(), ContentValidator.validate(Fixtures.course()))
        for (exercise in listOf(choice, tap, typing, matching)) {
            assertEquals(emptyList<String>(), ContentValidator.validate(Course(listOf(dayWith(exercise)))))
        }
    }

    // Unique IDs

    @Test
    fun duplicateDay() = assertError("duplicate day '1'", day1, day1)

    @Test
    fun duplicateWordId() = assertError(
        "duplicate word id 'd1-w1'",
        day1.copy(words = day1.words.dropLast(1) + day1.words.first()),
    )

    @Test
    fun duplicateLessonId() = assertError(
        "duplicate lesson id 'd1-l1'",
        day1.copy(lessons = day1.lessons.dropLast(1) + day1.lessons.first()),
    )

    @Test
    fun duplicateExerciseIdAcrossDays() = assertError(
        "duplicate exercise id 'd1-l1-e1'",
        day1,
        Fixtures.reviewDay().copy(lessons = listOf(day1.lessons.first().copy(id = "other"))),
    )

    // Multiple Choice has exactly one correct option

    @Test
    fun choiceAnswerOutOfRange() = assertError("points at no option", dayWith(choice.copy(answerIndex = 2)))

    @Test
    fun choiceNegativeAnswer() = assertError("points at no option", dayWith(choice.copy(answerIndex = -1)))

    @Test
    fun choiceRepeatedOption() =
        assertError("not exactly one correct", dayWith(choice.copy(options = listOf("a", "a "))))

    @Test
    fun choiceSingleOption() = assertError("at least 2 options", dayWith(choice.copy(options = listOf("a"))))

    // Tap tiles contain the correct order

    @Test
    fun tapMissingTile() =
        assertError("do not contain", dayWith(tap.copy(correctOrder = listOf("I", "am", "Tom"))))

    @Test
    fun tapWordNeededTwice() =
        assertError("do not contain", dayWith(tap.copy(correctOrder = listOf("I", "I"))))

    @Test
    fun tapEmptyOrder() = assertError("correctOrder is empty", dayWith(tap.copy(correctOrder = emptyList())))

    // Typing has at least one accepted answer

    @Test
    fun typingNoAnswer() =
        assertError("acceptedAnswers is empty", dayWith(typing.copy(acceptedAnswers = emptyList())))

    @Test
    fun typingBlankAnswer() =
        assertError("acceptedAnswers is empty", dayWith(typing.copy(acceptedAnswers = listOf(" "))))

    // Typing and Tap need a written prompt; audio is optional

    @Test
    fun typingBlankPrompt() = assertError("prompt is empty", dayWith(typing.copy(prompt = "")))

    @Test
    fun tapBlankPrompt() = assertError("prompt is empty", dayWith(tap.copy(prompt = " ")))

    @Test
    fun blankOptionalAudio() = assertError("audioText is empty", dayWith(typing.copy(audioText = "")))

    // Every wordId exists

    @Test
    fun unknownWordId() = assertError("'nope' is not taught", dayWith(choice.copy(wordIds = listOf("nope"))))

    @Test
    fun wordFromLaterDay() = assertError(
        "'d2-w1' is not taught",
        dayWith(choice.copy(wordIds = listOf("d2-w1"))),
        Fixtures.contentDay(2),
    )

    // Day shape

    @Test
    fun tooFewWords() = assertError("needs 30 new words, has 29", day1.copy(words = day1.words.drop(1)))

    @Test
    fun tooFewLessons() = assertError("needs 7 lessons, has 6", day1.copy(lessons = day1.lessons.dropLast(1)))

    @Test
    fun contentDayWithoutGrammar() =
        assertError("needs a grammar rule", day1.copy(notes = day1.notes.copy(grammar = null)))

    @Test
    fun reviewDaysTakeNoNewWords() {
        for (number in listOf(7, 14, 21, 28, 35, 42)) {
            assertError(
                "day $number: a review day must have no new words",
                Fixtures.contentDay(number),
            )
        }
    }

    @Test
    fun reviewDayWithoutLessons() =
        assertError("needs lessons", day1, Fixtures.reviewDay().copy(lessons = emptyList()))

    @Test
    fun dayOutsideCourse() = assertError("day must be in 1..45", day1.copy(day = 46))

    // Nothing is blank

    @Test
    fun emptyLesson() = assertError(
        "has no exercises",
        day1.copy(lessons = listOf(day1.lessons.first().copy(exercises = emptyList())) + day1.lessons.drop(1)),
    )

    @Test
    fun blankWordMeaning() = assertError(
        "meaning is empty",
        day1.copy(words = listOf(day1.words.first().copy(meaning = "")) + day1.words.drop(1)),
    )

    @Test
    fun blankGoal() = assertError("goal is empty", day1.copy(notes = day1.notes.copy(goal = "")))

    @Test
    fun grammarWithoutExamples() = assertError(
        "grammar examples",
        day1.copy(notes = day1.notes.copy(grammar = day1.notes.grammar!!.copy(examples = emptyList()))),
    )

    @Test
    fun matchingOnePair() =
        assertError("at least 2 pairs", dayWith(matching.copy(pairs = matching.pairs.take(1))))

    @Test
    fun matchingRepeatedSide() = assertError(
        "ambiguous",
        dayWith(matching.copy(pairs = listOf(MatchPair("a", "1"), MatchPair("b", "1")))),
    )

    @Test
    fun matchingEmptySide() = assertError(
        "empty side",
        dayWith(matching.copy(pairs = listOf(MatchPair("a", ""), MatchPair("b", "2")))),
    )

    @Test
    fun speakingBlankTarget() =
        assertError("targetText is empty", dayWith(Exercise.Speaking("x", emptyList(), "")))

    @Test
    fun modelAnswerBlank() = assertError(
        "modelAnswer is empty",
        dayWith(Exercise.ModelAnswerCard("x", emptyList(), "Write", "")),
    )
}
