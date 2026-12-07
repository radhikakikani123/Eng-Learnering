package com.englearn.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class LaunchTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /** Saved progress is read off the main thread, so screens arrive a moment later. */
    private fun waitFor(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tap(text: String) {
        waitFor(text)
        compose.onNodeWithText(text).performClick()
    }

    @Test
    fun appLaunchesOnTheDayScreen() {
        waitFor("Day 1 of 45")
        compose.onNodeWithText("Day 1 of 45").assertIsDisplayed()
    }

    /** One test, so it does not depend on what another left saved. */
    @Test
    fun lessonNotesLeadIntoLessonOne() {
        tap("Read lesson notes")
        tap("Next page")
        tap("Start the exercises")
        waitFor("1/12")
    }
}
