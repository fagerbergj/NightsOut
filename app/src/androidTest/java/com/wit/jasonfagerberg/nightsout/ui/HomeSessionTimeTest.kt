package com.wit.jasonfagerberg.nightsout.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.espresso.assertion.ViewAssertions
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wit.jasonfagerberg.nightsout.main.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression guards for #132: session-time chips open a picker, and the
 * Add Drink Back arrow returns to Home on the first tap.
 *
 * Clicks use the merged semantics tree (the clickable parent carries the
 * OnClick action, per ShellNavigationTest); existence waits use the
 * unmerged tree.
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
        composeRule.onNodeWithText("START DRINKING").performClick()
        // the Android TimePickerDialog is not part of the Compose semantics
        // tree; wait for its neutral "Now" button before pressing back so
        // the back press dismisses the dialog, not the activity
        val deadline = System.currentTimeMillis() + 10_000
        var dialogShown = false
        while (System.currentTimeMillis() < deadline && !dialogShown) {
            try {
                Espresso.onView(ViewMatchers.withText("Now"))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()))
                dialogShown = true
            } catch (_: Exception) {
                Thread.sleep(200)
            }
        }
        assertTrue("TimePickerDialog did not open from the START chip", dialogShown)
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
        composeRule.onNodeWithText("Add Drink").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Back", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
