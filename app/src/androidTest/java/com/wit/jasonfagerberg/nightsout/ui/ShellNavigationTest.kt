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
import com.wit.jasonfagerberg.nightsout.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/**
 * Shell regression guard for #130: one top bar per destination, distinct nav icons.
 *
 * TopAppBar and NavigationBarItem merge their descendants into a single
 * semantics node, so title/icon assertions query the unmerged tree (where the
 * Text and Icon nodes always exist), and only the NavigationBarItem click
 * uses the merged node, which carries the OnClick action.
 */
@RunWith(AndroidJUnit4::class)
class ShellNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsSingleTonightTopBarAndNoLegacyHeader() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true)
                .fetchSemanticsNodes().size == 1
        }
        composeRule.onAllNodesWithText("Tonight", useUnmergedTree = true).assertCountEquals(1)
        composeRule.onNodeWithText("Nights Out").assertDoesNotExist()
    }

    @Test
    fun bottomNavShowsDistinctIconsForHomeLogAndProfile() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Home", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Home", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Log", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Profile", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Home", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Log", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Profile", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun tappingProfileShowsEditableForm() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Profile", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        // The merged NavigationBarItem node carries the click action.
        composeRule.onNodeWithText("Profile").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Weight", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        // The form renders on a fresh install too: no saved profile is needed
        // to reach the weight and sex controls.
        composeRule.onNodeWithText("Weight", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Male", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Female", useUnmergedTree = true).assertIsDisplayed()
        // When unconfigured (fresh install on CI's clean emulator), the setup
        // banner must be shown above the form; on a reused install with a
        // saved profile it is hidden, so gate the assertion on the same
        // profileInit source of truth the UI uses.
        val profileInit = runBlocking {
            GlobalContext.get().get<SettingsRepository>().profileInit.first()
        }
        if (!profileInit) {
            composeRule.onNodeWithText("Set up your profile", useUnmergedTree = true).assertIsDisplayed()
        } else {
            // Once a profile is saved the banner must be gone, not just hidden
            // behind the (always rendered) form.
            composeRule.onNodeWithText("Set up your profile", useUnmergedTree = true).assertDoesNotExist()
        }
    }

    @Test
    fun tappingLogShowsDrinkLogTopBar() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Log", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        // The merged NavigationBarItem node carries the click action.
        composeRule.onNodeWithText("Log").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Drink Log", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Drink Log", useUnmergedTree = true).assertIsDisplayed()
    }
}
