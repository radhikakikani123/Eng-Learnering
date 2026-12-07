package com.englearn.app.ui.lesson

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.englearn.app.content.loadDay
import com.englearn.app.ui.theme.EngLearnTheme
import com.englearn.shared.Heard
import com.englearn.shared.content.ContentException
import com.englearn.shared.content.Exercise
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

/** Plays the real Day 1 lessons on the computer. Sound is not covered. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp")
class LessonScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val played = mutableListOf<Pair<String, Boolean>>()
    private var exits = 0
    private var continues = 0
    private var micStarts = 0

    private val day by lazy { compose.activity.assets.loadDay(1) }

    private fun lesson(index: Int) = LessonViewModel(index) { day }

    /** A lesson made of the first exercise of one type, taken from Day 1. */
    private inline fun <reified T : Exercise> only(count: Int = 1, noinline keep: (T) -> Boolean = { true }): LessonViewModel {
        val picked = day.lessons.flatMap { it.exercises }.filterIsInstance<T>().filter(keep).take(count)
        val lessons = listOf(day.lessons.first().copy(exercises = picked))
        return LessonViewModel(0) { day.copy(lessons = lessons) }
    }

    private val LessonViewModel.playing get() = state as LessonState.Playing

    private fun show(model: LessonViewModel, voiceMissing: Boolean = false, micAvailable: Boolean = true) = model.also {
        compose.setContent {
            EngLearnTheme {
                LessonContent(
                    viewModel = it,
                    audio = Audio(voiceMissing, play = { text, slow -> played += text to slow }, installVoice = {}),
                    mic = Mic(micAvailable, start = { micStarts++; it.listening() }, stop = { it.stoppedListening() }),
                    onExit = { exits++ },
                    onContinue = { continues++ },
                )
            }
        }
    }

    private fun tag(tag: String) = compose.onNodeWithTag(tag).performScrollTo()

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun type(text: String) {
        tag("answer").performTextClearance()
        compose.onNodeWithTag("answer").performTextInput(text)
    }

    /** Answers the exercise on screen, right or wrong, and leaves the feedback showing. */
    private fun answer(model: LessonViewModel, correctly: Boolean = true) {
        when (val e = model.playing.exercise) {
            is Exercise.MultipleChoice -> {
                tag("option-${if (correctly) e.answerIndex else (e.answerIndex + 1) % e.options.size}").performClick()
                tap("Check")
            }
            is Exercise.Typing -> {
                type(if (correctly) e.acceptedAnswers.first() else "zzz")
                tap("Check")
            }
            is Exercise.Tap -> {
                val spare = e.tiles.indices.toMutableList()
                val order = e.correctOrder.map { word -> spare.first { e.tiles[it] == word }.also(spare::remove) }
                (if (correctly) order else order.reversed()).forEach { tag("tile-$it").performClick() }
                tap("Check")
            }
            is Exercise.Matching -> {
                if (!correctly) {
                    tag("left-0").performClick()
                    tag("right-1").performClick()
                }
                e.pairs.indices.forEach {
                    tag("left-$it").performClick()
                    tag("right-$it").performClick()
                }
            }
            is Exercise.Speaking -> if (correctly) {
                compose.onNodeWithText("I said it (if the microphone does not work)").performScrollTo().performClick()
            } else {
                hear(model, "banana")
            }
            else -> error("no screen for $e")
        }
    }

    private fun hear(model: LessonViewModel, vararg guesses: String) = says(model, Heard.Words(guesses.toList()))

    private fun says(model: LessonViewModel, heard: Heard) {
        compose.runOnUiThread { model.heard(model.playing.run.position, heard) }
        compose.waitForIdle()
    }

    private fun mic() = compose.onNodeWithContentDescription("Tap to speak").performScrollTo()

    private val target get() = "What is your name?"

    private fun speaking() = only<Exercise.Speaking> { it.targetText == target }

    @Test
    fun aGoodMatchPasses() {
        val model = show(speaking())
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        mic().performClick()
        assertEquals(1, micStarts)
        compose.onNodeWithText("Listening…").assertExists()
        // The best of the recognizer's guesses counts.
        hear(model, "what is your game", "what's your name")
        compose.onNodeWithText("We heard: \"what's your name\" (100% match).").assertExists()
        compose.onNodeWithText("Correct.").assertIsDisplayed()
        mic().assertIsNotEnabled()
        tap("Continue")
        compose.onNodeWithText("1 of 1 correct on the first try").assertIsDisplayed()
    }

    @Test
    fun aLowMatchCanBeTriedAgain() {
        val model = show(speaking())
        hear(model, "what is your game")
        compose.onNodeWithText("We heard: \"what is your game\" (75% match). Try again, or Continue to move on.")
            .assertExists()
        assertEquals(null, model.playing.run.answered)
        hear(model, "what is your name")
        assertEquals(true, model.playing.run.answered)
    }

    @Test
    fun leavingALowMatchBehindIsAMiss() {
        val model = show(speaking())
        play(model, false)
        compose.onNodeWithText("2/2").assertIsDisplayed()
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        play(model, true)
        compose.onNodeWithText("0 of 1 correct on the first try\nYou need 80% to pass.").assertIsDisplayed()
    }

    @Test
    fun hearingNothingIsNotAMiss() {
        val model = show(speaking())
        mic().performClick()
        says(model, Heard.Silence)
        compose.onNodeWithText("We did not hear you. Try again.").assertExists()
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        assertEquals(null, model.playing.run.answered)
    }

    @Test
    fun withoutAMicrophoneOnlyISaidItIsOffered() {
        val model = show(speaking(), micAvailable = false)
        compose.onNodeWithContentDescription("Tap to speak").assertDoesNotExist()
        compose.onNodeWithText("I said it").performScrollTo().performClick()
        assertEquals(true, model.playing.run.answered)
    }

    @Test
    fun aLateResultDoesNotLandOnTheNextExercise() {
        val model = show(only<Exercise.Speaking>(2))
        val first = model.listening()!!
        play(model, true)
        compose.runOnUiThread { model.heard(first, Heard.Words(listOf("banana"))) }
        assertEquals(SpeechTry(), model.playing.draft.speech)
    }

    private fun play(model: LessonViewModel, vararg answers: Boolean) = answers.forEach {
        answer(model, it)
        tap("Continue")
    }

    /** Every Day 1 exercise that has a screen can be solved through that screen. */
    private fun solveWholeLesson(index: Int) {
        val model = show(lesson(index))
        val total = model.playing.run.total
        play(model, *BooleanArray(total) { true })
        compose.onNodeWithText("$total of $total correct on the first try").assertIsDisplayed()
    }

    @Test fun solvesLesson1() = solveWholeLesson(0)

    @Test fun solvesLesson2() = solveWholeLesson(1)

    @Test fun solvesLesson3() = solveWholeLesson(2)

    @Test fun solvesLesson4() = solveWholeLesson(3)

    @Test fun solvesLesson5() = solveWholeLesson(4)

    @Test fun solvesLesson6() = solveWholeLesson(5)

    @Test fun solvesLesson7() = solveWholeLesson(6)

    @Test
    fun aMissIsAskedAgainOnce() {
        val model = show(only<Exercise.MultipleChoice>(2))
        val first = model.playing.exercise as Exercise.MultipleChoice
        answer(model, correctly = false)
        val right = first.options[first.answerIndex]
        compose.onNodeWithText("Not quite. The answer is: $right. We will ask again at the end.").assertIsDisplayed()
        compose.onNodeWithTag("option-0").assertIsNotEnabled()
        tap("Continue")
        compose.onNodeWithText("2/3").assertIsDisplayed()
        play(model, true)
        compose.onNodeWithText("3/3").assertIsDisplayed()
        assertEquals(first, model.playing.exercise)
        answer(model, correctly = false)
        compose.onNodeWithText("Not quite. The answer is: $right.").assertIsDisplayed()
        tap("Continue")
        compose.onNodeWithText("1 of 2 correct on the first try\nYou need 80% to pass.").assertIsDisplayed()
    }

    @Test
    fun underEightyPercentOffersTryAgainOrContinue() {
        val model = show(only<Exercise.MultipleChoice>(2))
        play(model, false, true, true)
        compose.onNodeWithText("Try again").assertIsDisplayed()
        tap("Continue")
        assertEquals(1, continues)
        tap("Try again")
        compose.onNodeWithText("1/2").assertIsDisplayed()
        play(model, true, true)
        compose.onNodeWithText("Lesson passed").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
    }

    @Test
    fun choiceCheckWaitsForAPick() {
        show(lesson(0))
        compose.onNodeWithText("1/12").assertIsDisplayed()
        compose.onNodeWithText("Check").assertIsNotEnabled()
        tag("option-0").performClick()
        compose.onNodeWithTag("option-0").assertIsSelected()
        compose.onNodeWithText("Check").assertIsEnabled()
    }

    @Test
    fun typingNeedsTextAndIgnoresMarks() {
        val model = show(only<Exercise.Typing> { it.audioText != null })
        val accepted = (model.playing.exercise as Exercise.Typing).acceptedAnswers.first()
        compose.onNodeWithText("Check").assertIsNotEnabled()
        type(" . ")
        compose.onNodeWithText("Check").assertIsNotEnabled()
        type("${accepted.uppercase()}.")
        tap("Check")
        compose.onNodeWithText("Correct.").assertIsDisplayed()
        // The field is locked once checked.
        compose.onNodeWithTag("answer").assertTextContains("${accepted.uppercase()}.")
    }

    @Test
    fun typingDictationCanPlaySlowly() {
        val model = show(only<Exercise.Typing> { it.audioText != null })
        val sound = (model.playing.exercise as Exercise.Typing).audioText!!
        compose.waitForIdle()
        tap("Play slowly")
        compose.onNodeWithContentDescription("Play the sound").performClick()
        assertEquals(listOf(sound to false, sound to true, sound to false), played)
    }

    @Test
    fun aTappedWordCanBePutBack() {
        show(only<Exercise.Tap>())
        compose.onNodeWithText("Check").assertIsNotEnabled()
        tag("tile-0").performClick()
        compose.onNodeWithTag("tile-0").assertDoesNotExist()
        tag("chosen-0").performClick()
        compose.onNodeWithTag("tile-0").assertExists()
        compose.onNodeWithText("Check").assertIsNotEnabled()
    }

    @Test
    fun wrongSentenceShowsTheRightOne() {
        val model = show(only<Exercise.Tap>())
        val order = (model.playing.exercise as Exercise.Tap).correctOrder.joinToString(" ")
        answer(model, correctly = false)
        compose.onNodeWithText("Not quite. The answer is: $order. We will ask again at the end.").assertIsDisplayed()
    }

    @Test
    fun matchedPairsLockAndAMistakeCounts() {
        val model = show(only<Exercise.Matching>())
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        tag("left-0").performClick()
        tag("right-1").performClick()
        compose.onNodeWithText("Not a pair. Try again.").assertIsDisplayed()
        tag("left-0").performClick()
        tag("right-0").performClick()
        compose.onNodeWithTag("left-0").assertIsNotEnabled()
        compose.onNodeWithText("1 of 5 pairs matched.").assertExists()
        (1..4).forEach {
            tag("left-$it").performClick()
            tag("right-$it").performClick()
        }
        compose.onNodeWithText("All matched, but not on the first try. We will ask again at the end.").assertIsDisplayed()
        assertEquals(false, model.playing.run.answered)
    }

    @Test
    fun aRepeatedItemStartsFresh() {
        val model = show(only<Exercise.Typing>())
        play(model, false)
        compose.onNodeWithText("2/2").assertIsDisplayed()
        compose.onNodeWithText("zzz").assertDoesNotExist()
        compose.onNodeWithText("Check").assertIsNotEnabled()
    }

    @Test
    fun eachExercisePlaysItsSoundOnce() {
        val model = show(lesson(0))
        val first = (model.playing.exercise as Exercise.MultipleChoice).audioText!!
        compose.waitForIdle()
        assertEquals(listOf(first to false), played)
        play(model, true)
        compose.waitForIdle()
        assertEquals((model.playing.exercise as Exercise.MultipleChoice).audioText, played.last().first)
        assertEquals(2, played.size)
    }

    @Test
    fun missingVoiceShowsTheText() {
        show(lesson(0), voiceMissing = true)
        compose.onNodeWithText("No English voice on this phone. The sound says:").assertIsDisplayed()
        compose.onNodeWithText("Install a voice").assertIsDisplayed()
    }

    @Test
    fun closeAndBackAskBeforeLeaving() {
        show(lesson(0))
        compose.onNodeWithContentDescription("Leave lesson").performClick()
        compose.onNodeWithText("Leave this lesson?").assertIsDisplayed()
        tap("Stay")
        assertEquals(0, exits)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Leave this lesson?").assertIsDisplayed()
        tap("Leave")
        assertEquals(1, exits)
    }

    @Test
    fun brokenContentShowsAMessage() {
        show(LessonViewModel(0) { throw ContentException("day01.json: bad") })
        compose.onNodeWithText("The lesson file is broken. day01.json: bad").assertIsDisplayed()
    }

    @Test
    fun missingContentShowsAMessage() {
        show(LessonViewModel(0) { throw IOException("course/day01.json") })
        compose.onNodeWithText("Cannot open the lesson").assertIsDisplayed()
    }
}
