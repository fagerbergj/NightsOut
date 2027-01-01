package com.wit.jasonfagerberg.nightsout.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wit.jasonfagerberg.nightsout.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

/**
 * Log navigation regression guard for #133: month and day controls move the
 * selection inside the Log destination instead of navigating back to Home.
 * Absolute month correctness is pinned by the JVM tests; the device date
 * varies here, so this test captures the current month title and selected-day
 * label and asserts they move by exactly one month / one day in the right
 * direction (a no-op or inverted arrow fails, not just a missing top bar).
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

        val initialTitle = monthTitle()
        val initialLabel = dayLabel()
        assertNotNull("calendar month title", initialTitle)
        assertNotNull("selected-day label", initialLabel)
        val initialMonth = parseMonthTitle(initialTitle!!)
        val initialDate = parseDayLabel(initialLabel!!, parseSubtitleYear())

        // Next month: title moves forward exactly one month, still on Log.
        composeRule.onNodeWithContentDescription("Next month", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { monthTitle() != initialTitle }
        assertEquals(initialMonth.plusMonths(1), parseMonthTitle(monthTitle()!!))
        composeRule.onNodeWithText("Drink Log", useUnmergedTree = true).assertIsDisplayed()

        // Previous month: title returns to the starting month.
        composeRule.onNodeWithContentDescription("Previous month", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { monthTitle() == initialTitle }

        // Previous day: label moves back exactly one day, still on Log.
        composeRule.onNodeWithContentDescription("Previous day", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { dayLabel() != initialLabel }
        assertEquals(
            initialDate.minusDays(1),
            parseDayLabel(dayLabel()!!, parseSubtitleYear())
        )
        composeRule.onNodeWithText("Drink Log", useUnmergedTree = true).assertIsDisplayed()

        // Next day: label returns to the starting day.
        composeRule.onNodeWithContentDescription("Next day", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) { dayLabel() == initialLabel }
        composeRule.onAllNodesWithText("Drink Log", useUnmergedTree = true).assertCountEquals(1)
        composeRule.onNodeWithText("Tonight", useUnmergedTree = true).assertDoesNotExist()
    }

    // An empty substring matches every Text node in the unmerged tree.
    private fun allTexts(): List<String> =
        composeRule.onAllNodesWithText("", substring = true, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { node ->
                node.config.getOrElse(SemanticsProperties.Text) { emptyList() }
            }
            .map { it.text }

    private fun monthTitle(): String? =
        allTexts().firstOrNull { MONTH_TITLE_REGEX.matches(it) }

    private fun dayLabel(): String? =
        allTexts().firstOrNull { DAY_LABEL_REGEX.matches(it) }

    private fun parseSubtitleYear(): Int {
        val subtitle = allTexts().first { SUBTITLE_REGEX.matches(it) }
        return SUBTITLE_REGEX.matchEntire(subtitle)!!.groupValues[3].toInt()
    }

    private fun parseMonthTitle(title: String): YearMonth {
        val match = MONTH_TITLE_REGEX.matchEntire(title)!!
        return YearMonth.of(match.groupValues[2].toInt(), MONTHS.indexOf(match.groupValues[1]) + 1)
    }

    private fun parseDayLabel(label: String, year: Int): LocalDate {
        val match = DAY_LABEL_REGEX.matchEntire(label)!!
        return LocalDate.of(year, MONTHS.indexOf(match.groupValues[2]) + 1, match.groupValues[3].toInt())
    }

    private companion object {
        val MONTHS = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val MONTH_TITLE_REGEX = Regex(
            "^(January|February|March|April|May|June|July|August|September|October|November|December) "
                + "(\\d{4})$"
        )
        val DAY_LABEL_REGEX = Regex(
            "^(Sunday|Monday|Tuesday|Wednesday|Thursday|Friday|Saturday), " +
                "(January|February|March|April|May|June|July|August|September|October|November|December) " +
                "(\\d{1,2})(st|nd|rd|th)$"
        )
        val SUBTITLE_REGEX = Regex(
            "^(January|February|March|April|May|June|July|August|September|October|November|December) "
                + "(\\d{1,2}), (\\d{4})$"
        )
    }
}
