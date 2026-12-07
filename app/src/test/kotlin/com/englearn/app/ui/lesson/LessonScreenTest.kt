package com.englearn.app.ui.lesson

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.englearn.app.content.loadDay
import com.englearn.app.ui.theme.EngLearnTheme
import com.englearn.shared.content.ContentException
import com.englearn.shared.content.Exercise
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

/** Plays the real Day 1 lesson 1 on the computer. Sound is not covered. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp")
class LessonScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val played = mutableListOf<String>()
    private var exits = 0

    private fun viewModel() = ChoiceLessonViewModel(0) { compose.activity.assets.loadDay(1) }

    private val ChoiceLessonViewModel.asking get() = state as LessonState.Asking

    private fun show(model: ChoiceLessonViewModel = viewModel(), voiceMissing: Boolean = false) = model.also {
        compose.setContent {
            EngLearnTheme {
                LessonContent(it, voiceMissing, onPlay = played::add, onInstallVoice = {}, onExit = { exits++ })
            }
        }
    }

    private fun tapOption(index: Int) = compose.onNodeWithTag("option-$index").performScrollTo().performClick()

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    @Test
    fun checkWaitsForAChoice() {
        show()
        compose.onNodeWithText("1/12").assertIsDisplayed()
        compose.onNodeWithText("Check").assertIsNotEnabled()
        tapOption(0)
        compose.onNodeWithTag("option-0").assertIsSelected()
        compose.onNodeWithText("Check").assertIsEnabled()
    }

    @Test
    fun rightAnswerSaysCorrect() {
        val model = show()
        tapOption(model.asking.exercise.answerIndex)
        tap("Check")
        compose.onNodeWithText("Correct.").assertIsDisplayed()
        tap("Continue")
        compose.onNodeWithText("2/12").assertIsDisplayed()
        assertEquals(1, model.asking.correctCount)
    }

    @Test
    fun wrongAnswerShowsTheRightOneAndLocksTheOptions() {
        val model = show()
        val exercise = model.asking.exercise
        tapOption((exercise.answerIndex + 1) % exercise.options.size)
        tap("Check")
        compose.onNodeWithText("Not quite. The answer is: ${exercise.options[exercise.answerIndex]}").assertIsDisplayed()
        compose.onNodeWithTag("option-${exercise.answerIndex}").assertIsNotEnabled()
        assertEquals(0, model.asking.correctCount)
    }

    @Test
    fun allTwelveLeadToTheScore() {
        val model = show()
        repeat(12) { question ->
            val exercise = model.asking.exercise
            // Miss the first one.
            tapOption(if (question == 0) (exercise.answerIndex + 1) % 3 else exercise.answerIndex)
            tap("Check")
            tap("Continue")
        }
        compose.onNodeWithText("11 of 12 correct").assertIsDisplayed()
        tap("Back to the day")
        assertEquals(1, exits)
    }

    @Test
    fun eachQuestionPlaysItsSoundAndCanReplay() {
        val model = show()
        val first = model.asking.exercise.audioText!!
        compose.waitForIdle()
        assertEquals(listOf(first), played)
        compose.onNodeWithContentDescription("Play the sound").performClick()
        assertEquals(listOf(first, first), played)
        tapOption(0)
        tap("Check")
        tap("Continue")
        compose.waitForIdle()
        assertEquals(model.asking.exercise.audioText, played.last())
        assertEquals(3, played.size)
    }

    @Test
    fun missingVoiceShowsTheText() {
        show(voiceMissing = true)
        compose.onNodeWithText("No English voice on this phone. The sound says:").assertIsDisplayed()
        compose.onNodeWithText("Install a voice").assertIsDisplayed()
    }

    @Test
    fun closeAndBackAskBeforeLeaving() {
        show()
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
        show(ChoiceLessonViewModel(0) { throw ContentException("day01.json: bad") })
        compose.onNodeWithText("The lesson file is broken. day01.json: bad").assertIsDisplayed()
    }

    @Test
    fun missingContentShowsAMessage() {
        show(ChoiceLessonViewModel(0) { throw IOException("course/day01.json") })
        compose.onNodeWithText("Cannot open the lesson").assertIsDisplayed()
    }

    @Test
    fun aLessonWithOtherTypesIsRefused() {
        val day = compose.activity.assets.loadDay(1)
        val mixed = day.lessons.indexOfFirst { lesson -> lesson.exercises.any { it !is Exercise.MultipleChoice } }
        show(ChoiceLessonViewModel(mixed) { day })
        compose.onNodeWithText("This lesson cannot be played yet.").assertIsDisplayed()
    }
}
