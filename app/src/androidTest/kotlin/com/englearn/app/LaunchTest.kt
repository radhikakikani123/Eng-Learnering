package com.englearn.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class LaunchTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesOnTheDayScreen() {
        compose.onNodeWithText("Day 1 of 45").assertIsDisplayed()
    }

    @Test
    fun lessonOneOpensFromTheBundledContent() {
        compose.onNodeWithText("Lesson 1 · Warm-up").performClick()
        compose.onNodeWithText("1/12").assertIsDisplayed()
    }
}
