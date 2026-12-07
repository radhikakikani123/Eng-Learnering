package com.englearn.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Starts the real activity on the computer. It does not replace a launch on a phone. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class AppStartTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun activityStartsOnTheDayScreen() {
        compose.onNodeWithText("Day 1 of 45").assertIsDisplayed()
    }

    /** Recreating the activity is what rotating the phone does. */
    @Test
    fun anAnsweredQuestionSurvivesRotation() {
        compose.onNodeWithText("Lesson 1 · Warm-up").performClick()
        compose.onNodeWithTag("option-0").performScrollTo().performClick()
        compose.onNodeWithText("Check").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("1/12").assertIsDisplayed()
        compose.onNodeWithText("Continue").assertIsDisplayed()
    }
}
