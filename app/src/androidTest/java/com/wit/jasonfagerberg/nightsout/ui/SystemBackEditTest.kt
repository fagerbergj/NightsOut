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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression guard: leaving an edit via system/gesture Back must clear the
 * edit target, so the next Add Drink submit appends instead of replacing
 * the drink that was being edited. The NavHost BackHandler routes
 * add_drink Back through AddDrinkViewModel.navigateBack for this.
 */
@RunWith(AndroidJUnit4::class)
class SystemBackEditTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun systemBackFromEditThenAddAppendsInsteadOfReplacing() {
        waitForHome()
        addDrink(name = "Beer", abv = "5.0", amount = "12")
        waitForDrink("Beer")

        // open the edit form for Beer, then leave via system Back
        composeRule.onNodeWithContentDescription("Edit").performClick()
        waitForAddDrink()
        Espresso.pressBack()
        waitForHome()

        // the next add must append: both drinks stay in Tonight's list
        addDrink(name = "Wine", abv = "12.0", amount = "5")
        waitForDrink("Beer")
        waitForDrink("Wine")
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
