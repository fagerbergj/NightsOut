package com.wit.jasonfagerberg.nightsout.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEditable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wit.jasonfagerberg.nightsout.main.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression guards for #138: Home exposes a Log Session action that saves
 * tonight's drinks to today's Drink Log entry, with an overwrite dialog when
 * today is already logged.
 *
 * The tests share the app's on-device database like the rest of the suite,
 * and other classes (e.g. SystemBackEditTest) leave drinks in tonight's
 * session, so every test first clears Tonight through the UI via
 * [ensureEmptyTonight] instead of assuming an empty ambient session.
 */
@RunWith(AndroidJUnit4::class)
class HomeLogSessionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun logSessionHiddenWhenNoDrinks() {
        waitForHome()
        ensureEmptyTonight()
        composeRule.onNodeWithText("Log Session", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun logSessionSavesTonightAndShowsInLog() {
        waitForHome()
        ensureEmptyTonight()
        addDrink(name = "Beer", abv = "5.0", amount = "12")
        waitForDrink("Beer")

        logTonight()

        switchToLog()
        waitForLogDrink("Beer")
        assertTrue(
            "Log still shows the empty state",
            composeRule.onAllNodesWithText(
                "No drinks logged on",
                substring = true,
                useUnmergedTree = true
            ).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun overwriteDialogCancelKeepsSessionAndUpdateReplaces() {
        waitForHome()
        ensureEmptyTonight()
        addDrink(name = "Beer", abv = "5.0", amount = "12")
        logTonight()

        addDrink(name = "Wine", abv = "12.0", amount = "5")
        waitForDrink("Wine")

        tapLogSession()
        waitForUpdateDialog()
        composeRule.onNodeWithText("Cancel").performClick()
        waitUntilGone("Update Log")
        // Cancel must leave tonight's session untouched.
        waitForDrink("Wine")

        tapLogSession()
        waitForUpdateDialog()
        composeRule.onNodeWithText("Update").performClick()
        waitForNoDrinksYet()

        switchToLog()
        waitForLogDrink("Wine")
        assertTrue(
            "Update did not replace Beer",
            composeRule.onAllNodesWithText("Beer", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        )
    }

    /**
     * Deletes tonight's drinks one at a time through the UI until Tonight is
     * stably empty, so tests do not depend on what earlier test classes left
     * in the shared session. A no-op when Tonight is already empty.
     *
     * Home's first frame composes with the default empty state before
     * `refreshCurrentSession()` loads the saved session, so a single empty
     * sighting proves nothing: leftovers can reappear after it. Only settle
     * once the empty state has been continuously visible for
     * [SETTLE_MS] with no `Delete Drink` nodes appearing, deleting again
     * whenever one does.
     */
    private fun ensureEmptyTonight() {
        var emptySince: Long? = null
        composeRule.waitUntil(timeoutMillis = 30_000) {
            if (deleteFirstDrinkIfPresent()) {
                emptySince = null
                return@waitUntil false
            }
            if (isNoDrinksYetVisible()) {
                if (emptySince == null) emptySince = System.currentTimeMillis()
                System.currentTimeMillis() - emptySince!! >= SETTLE_MS
            } else {
                emptySince = null
                false
            }
        }
        waitForNoDrinksYet()
    }

    private fun deleteFirstDrinkIfPresent(): Boolean = try {
        composeRule.onAllNodesWithContentDescription(
            "Delete Drink",
            useUnmergedTree = true
        )[0].performClick()
        true
    } catch (_: Throwable) {
        // No deletable drink visible; the caller decides what that means.
        false
    }

    private companion object {
        // How long the empty state must stay continuously visible (with no
        // Delete Drink nodes appearing) before Tonight counts as settled.
        // The initial session load is a local DB read, well under this.
        const val SETTLE_MS = 2_000L
    }

    private fun isNoDrinksYetVisible(): Boolean = try {
        composeRule.onNodeWithText("No Drinks Yet", useUnmergedTree = true)
            .assertIsDisplayed()
        true
    } catch (_: Throwable) {
        false
    }

    /**
     * Taps Log Session, confirming the overwrite dialog if today already has
     * a log, then waits until both the saved Snackbar has been seen and the
     * session is cleared. The Snackbar and the cleared state are observed in
     * a single poll loop: the Snackbar auto-dismisses after a few seconds,
     * so waiting for the cleared state first and only then looking for the
     * Snackbar can miss it entirely on a slow device.
     */
    private fun logTonight() {
        tapLogSession()
        var sawSnackbar = false
        var confirmedDialog = false
        composeRule.waitUntil(timeoutMillis = 30_000) {
            if (!sawSnackbar) {
                sawSnackbar = composeRule.onAllNodesWithText(
                    "Session logged to Drink Log",
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
            }
            if (!confirmedDialog && isUpdateDialogVisible()) {
                try {
                    composeRule.onNodeWithText("Update").performClick()
                    confirmedDialog = true
                } catch (_: Throwable) {
                    // Confirm button not ready yet; retry on the next poll.
                }
            }
            sawSnackbar && isNoDrinksYetVisible()
        }
    }

    private fun isUpdateDialogVisible(): Boolean = try {
        composeRule.onNodeWithText("Update Log", useUnmergedTree = true)
            .assertIsDisplayed()
        true
    } catch (_: Throwable) {
        false
    }

    private fun tapLogSession() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNode(hasScrollToIndexAction())
                    .performScrollToNode(hasText("Log Session"))
                composeRule.onNodeWithText("Log Session", useUnmergedTree = true)
                    .assertIsDisplayed()
                true
            } catch (_: Throwable) {
                false
            }
        }
        composeRule.onNodeWithText("Log Session").performClick()
    }

    private fun waitForUpdateDialog() {
        composeRule.waitUntil(timeoutMillis = 10_000) { isUpdateDialogVisible() }
    }

    private fun waitUntilGone(text: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(text, useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
    }

    private fun waitForNoDrinksYet() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                // On shorter screens, the BAC hero card and the empty-list
                // placeholder cannot both fit in view at once after scrolling
                // down to Log Session, so scroll to each before asserting.
                composeRule.onNode(hasScrollToIndexAction())
                    .performScrollToNode(hasText("No Drinks Yet"))
                composeRule.onNodeWithText("No Drinks Yet", useUnmergedTree = true)
                    .assertIsDisplayed()
                composeRule.onNode(hasScrollToIndexAction())
                    .performScrollToNode(hasText("0.000%"))
                composeRule.onNodeWithText("0.000%", useUnmergedTree = true)
                    .assertIsDisplayed()
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun switchToLog() {
        composeRule.onNodeWithText("Log").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Drink Log", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForLogDrink(name: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNode(hasScrollToIndexAction())
                    .performScrollToNode(hasText(name))
                composeRule.onNodeWithText(name, useUnmergedTree = true)
                    .assertIsDisplayed()
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun waitForHome() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForAddDrink() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Back", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForDrink(name: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNode(hasScrollToIndexAction())
                    .performScrollToNode(hasText(name))
                composeRule.onNodeWithText(name, useUnmergedTree = true)
                    .assertIsDisplayed()
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun addDrink(name: String, abv: String, amount: String) {
        composeRule.onNodeWithContentDescription("Add Drink").performClick()
        waitForAddDrink()
        // editable fields in form order: name, ABV, amount
        composeRule.onAllNodes(isEditable())[0].performTextReplacement(name)
        composeRule.onAllNodes(isEditable())[1].performTextReplacement(abv)
        composeRule.onAllNodes(isEditable())[2].performTextReplacement(amount)
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Add").performClick()
        waitForHome()
    }
}
