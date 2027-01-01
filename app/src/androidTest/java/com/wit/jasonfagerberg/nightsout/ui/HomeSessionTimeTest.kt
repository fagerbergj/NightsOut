package com.wit.jasonfagerberg.nightsout.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wit.jasonfagerberg.nightsout.main.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression guards for #132: session-time chips open a picker, and the
 * Add Drink Back arrow returns to Home on the first tap.
 */
@RunWith(AndroidJUnit4::class)
class HomeSessionTimeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startChipOpensTimePickerAndDismisses() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("START DRINKING", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("START DRINKING", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        // the Android TimePickerDialog is not part of the Compose semantics
        // tree; dismissing it with the system Back key proves it opened
        Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("START DRINKING", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("START DRINKING", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun addDrinkBackArrowReturnsToHome() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Add Drink", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithContentDescription("Back", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
