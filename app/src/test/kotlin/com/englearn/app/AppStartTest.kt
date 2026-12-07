package com.englearn.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.englearn.app.content.loadDay
import com.englearn.shared.content.Exercise
import com.englearn.shared.progress.LessonScore
import com.englearn.shared.progress.answerRows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Starts the real activity on the computer. It does not replace a launch on a phone. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp")
class AppStartTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /** Saved progress is read off the main thread, so screens arrive a moment later. */
    private fun waitFor(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    /** The count under the top bar, whose total grows by one after a miss. */
    private fun waitForQuestion(number: Int) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText("$number/", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tap(text: String) {
        waitFor(text)
        compose.onNodeWithText(text).performClick()
    }

    private fun startFirstLesson() {
        tap("Read lesson notes")
        tap("Next page")
        tap("Start the exercises")
        waitFor("1/12")
    }

    private fun answerFirstOption() {
        compose.onNodeWithTag("option-0").performScrollTo().performClick()
        tap("Check")
    }

    @Test
    fun activityStartsOnTheDayScreen() {
        waitFor("Read lesson notes")
        compose.onNodeWithText("Day 1").assertIsDisplayed()
        compose.onNodeWithText("Day 1 of 45").assertIsDisplayed()
        compose.onNodeWithText("2 pages · opens after the exercises").assertExists()
        compose.onNodeWithText("streak", substring = true).assertDoesNotExist()
    }

    @Test
    fun theNotesShowTheWordsAndTheRule() {
        tap("Read lesson notes")
        waitFor("Lesson notes · page 1 of 2")
        compose.onNodeWithText("New words (30)").assertExists()
        compose.onNodeWithText("Rule: am, is, are").assertExists()
        tap("Next page")
        compose.onNodeWithContentDescription("Play hello").assertExists()
    }

    /** Recreating the activity is what rotating the phone does. */
    @Test
    fun anAnsweredQuestionSurvivesRotation() {
        startFirstLesson()
        answerFirstOption()
        compose.activityRule.scenario.recreate()
        waitFor("1/12")
        compose.onNodeWithText("Continue").assertIsDisplayed()
    }

    /** A new activity has none of the old screen state, only what was saved. */
    @Test
    fun aClosedAppComesBackToTheNextQuestion() {
        startFirstLesson()
        answerFirstOption()
        tap("Continue")
        waitForQuestion(2)
        compose.activityRule.scenario.close()
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Continue lesson 1")
            waitForQuestion(2)
        }
    }

    @Test
    fun finishingTheLastLessonOpensTheReviewNotes() {
        val app = compose.activity.application as EngLearnApp
        val day = app.assets.loadDay(1)
        compose.runOnUiThread {
            app.progress.readNotes(1)
            day.lessons.dropLast(1).forEach {
                val rows = answerRows(it.playable.first(), correct = true)
                app.progress.answered(day, it.id, rows, true, LessonScore(1, 1))
            }
        }
        tap("Continue lesson 7")
        val quiz = day.lessons.last().playable
        quiz.forEachIndexed { index, exercise ->
            waitFor("${index + 1}/${quiz.size}")
            when (exercise) {
                is Exercise.MultipleChoice ->
                    compose.onNodeWithTag("option-${exercise.answerIndex}").performScrollTo().performClick()
                is Exercise.Typing ->
                    compose.onNodeWithTag("answer").performScrollTo().performTextInput(exercise.acceptedAnswers.first())
                else -> error("the quiz has only choice and typing")
            }
            tap("Check")
            tap("Continue")
        }
        tap("Continue")
        waitFor("DAY 1 COMPLETE")
        compose.onNodeWithText("7/7").assertIsDisplayed()
        tap("Next page")
        compose.onNodeWithText("Three sentences to remember").assertExists()
        tap("Back to the day")
        waitFor("Read review notes")
    }
}
