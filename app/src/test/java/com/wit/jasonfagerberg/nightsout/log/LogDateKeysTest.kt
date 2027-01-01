package com.wit.jasonfagerberg.nightsout.log

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

class LogDateKeysTest {

    @Test
    fun `today key for January 1 2027 uses zero based month`() {
        val calendar = GregorianCalendar(2027, Calendar.JANUARY, 1)
        assertThat(LogDateKeys.todayKey(calendar)).isEqualTo(20270001)
    }

    @Test
    fun `parse round trips through fromParts`() {
        assertThat(LogDateKeys.fromParts(2027, Calendar.JANUARY, 1)).isEqualTo(20270001)
        assertThat(LogDateKeys.parse(20270001))
            .isEqualTo(LogDateKeys.Parts(year = 2027, monthZeroBased = 0, day = 1))
        assertThat(LogDateKeys.parse(20271131))
            .isEqualTo(LogDateKeys.Parts(year = 2027, monthZeroBased = 11, day = 31))
    }

    @Test
    fun `addDays crosses month and year boundaries`() {
        assertThat(LogDateKeys.addDays(20270001, -1)).isEqualTo(20261131)
        assertThat(LogDateKeys.addDays(20261131, 1)).isEqualTo(20270001)
        assertThat(LogDateKeys.addDays(20270031, 1)).isEqualTo(20270101)
    }

    @Test
    fun `addDays handles leap February`() {
        // February is monthZeroBased 1; 2024 is a leap year, 2023 is not.
        assertThat(LogDateKeys.addDays(20240128, 1)).isEqualTo(20240129)
        assertThat(LogDateKeys.addDays(20240129, 1)).isEqualTo(20240201)
        assertThat(LogDateKeys.addDays(20230128, 1)).isEqualTo(20230201)
    }

    @Test
    fun `shiftMonth rolls over year boundaries`() {
        assertThat(LogDateKeys.shiftMonth(2027, Calendar.DECEMBER, 1))
            .isEqualTo(2028 to Calendar.JANUARY)
        assertThat(LogDateKeys.shiftMonth(2027, Calendar.JANUARY, -1))
            .isEqualTo(2026 to Calendar.DECEMBER)
        assertThat(LogDateKeys.shiftMonth(2027, Calendar.JANUARY, 12))
            .isEqualTo(2028 to Calendar.JANUARY)
    }

    @Test
    fun `weekdayName indexes DateFormatSymbols by DAY_OF_WEEK`() {
        // January 1, 2027 is a Friday; January 3 is Sunday, January 4 is Monday.
        assertThat(LogDateKeys.weekdayName(20270001, Locale.US)).isEqualTo("Friday")
        assertThat(LogDateKeys.weekdayName(20270003, Locale.US)).isEqualTo("Sunday")
        assertThat(LogDateKeys.weekdayName(20270004, Locale.US)).isEqualTo("Monday")
    }

    @Test
    fun `weekdayName sweeps a full week starting Sunday`() {
        // January 3, 2027 is a Sunday; the following six days run to Saturday.
        val expected = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        val actual = (0..6).map { offset ->
            LogDateKeys.weekdayName(LogDateKeys.addDays(20270003, offset), Locale.US)
        }
        assertThat(actual).containsExactlyElementsOf(expected)
    }

    @Test
    fun `selectedDayLabel combines weekday and ordinal date`() {
        Locale.setDefault(Locale.US)
        assertThat(LogDateKeys.selectedDayLabel(20270001)).isEqualTo("Friday, January 1st")
        assertThat(LogDateKeys.selectedDayLabel(20270003)).isEqualTo("Sunday, January 3rd")
    }

    @Test
    fun `daysInMonth for January February and December`() {
        assertThat(LogDateKeys.daysInMonth(2027, Calendar.JANUARY)).isEqualTo(31)
        assertThat(LogDateKeys.daysInMonth(2024, Calendar.FEBRUARY)).isEqualTo(29)
        assertThat(LogDateKeys.daysInMonth(2023, Calendar.FEBRUARY)).isEqualTo(28)
        assertThat(LogDateKeys.daysInMonth(2027, Calendar.DECEMBER)).isEqualTo(31)
    }
}
