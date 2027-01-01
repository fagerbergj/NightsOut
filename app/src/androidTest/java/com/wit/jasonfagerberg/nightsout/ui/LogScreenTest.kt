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

/**
 * Log navigation regression guard for #133: month and day controls move the
 * selection inside the Log destination instead of navigating back to Home.
 * Absolute month correctness is pinned by the JVM tests; the device date
 * varies here, so this test only asserts relative navigation behavior.
 */
@RunWith(AndroidJUnit4::class)
class LogScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun monthAndDayNavigationStaysOnLog() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Log", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Log").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Drink Log", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Drink Log", useUnmergedTree = true).assertCountEquals(1)

        // Next month, then back: the Log top bar must still be the only one shown.
        composeRule.onNodeWithContentDescription("Next month", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Drink Log", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Previous month", useUnmergedTree = true).performClick()

        // Previous and next day: still on Log, never kicked back to Home.
        composeRule.onNodeWithContentDescription("Previous day", useUnmergedTree = true).performClick()
        composeRule.onNodeWithContentDescription("Next day", useUnmergedTree = true).performClick()
        composeRule.onAllNodesWithText("Drink Log", useUnmergedTree = true).assertCountEquals(1)
        composeRule.onNodeWithText("Tonight", useUnmergedTree = true).assertDoesNotExist()
    }
}
