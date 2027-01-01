package com.wit.jasonfagerberg.nightsout.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wit.jasonfagerberg.nightsout.main.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Shell regression guard for #130: one top bar per destination, distinct nav icons. */
@RunWith(AndroidJUnit4::class)
class ShellNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsSingleTonightTopBarAndNoLegacyHeader() {
        composeRule.onAllNodesWithText("Tonight").assertCountEquals(1)
        composeRule.onNodeWithText("Nights Out").assertDoesNotExist()
    }

    @Test
    fun bottomNavShowsDistinctIconsForHomeLogAndProfile() {
        composeRule.onNodeWithContentDescription("Home").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Log").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Profile").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Log").assertIsDisplayed()
        composeRule.onNodeWithText("Profile").assertIsDisplayed()
    }

    @Test
    fun tappingLogShowsDrinkLogTopBar() {
        composeRule.onNodeWithText("Log").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Drink Log").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Drink Log").assertIsDisplayed()
    }
}
