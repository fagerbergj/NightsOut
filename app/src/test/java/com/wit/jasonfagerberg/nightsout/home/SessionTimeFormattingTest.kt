package com.wit.jasonfagerberg.nightsout.home

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class SessionTimeFormattingTest {

    @Test
    fun `duration formats hours and minutes`() {
        assertThat(SessionTimeFormatting.formatSessionDuration(1260, 60)).isEqualTo("4 h 0 min")
        assertThat(SessionTimeFormatting.formatSessionDuration(1260, 137)).isEqualTo("5 h 17 min")
        assertThat(SessionTimeFormatting.formatSessionDuration(780, 780)).isEqualTo("0 h 0 min")
    }

    @Test
    fun `duration wraps past midnight`() {
        assertThat(SessionTimeFormatting.formatSessionDuration(1380, 60)).isEqualTo("2 h 0 min")
    }

    @Test
    fun `duration is null when either time is unset`() {
        assertThat(SessionTimeFormatting.formatSessionDuration(-1, 60)).isNull()
        assertThat(SessionTimeFormatting.formatSessionDuration(1260, -1)).isNull()
        assertThat(SessionTimeFormatting.formatSessionDuration(-1, -1)).isNull()
    }

    @Test
    fun `estimated sober time counts forward from end time`() {
        // 0.10 -> (0.10 - 0.04) / 0.015 = 4h -> 1:00 AM + 4h = 5:00 AM
        assertThat(SessionTimeFormatting.estimatedSoberTimeMin(60, 0.10)).isEqualTo(300)
    }

    @Test
    fun `estimated sober time wraps past midnight`() {
        // 0.10 -> 4h -> 11:00 PM + 4h = 3:00 AM
        assertThat(SessionTimeFormatting.estimatedSoberTimeMin(1380, 0.10)).isEqualTo(180)
    }

    @Test
    fun `estimated sober time is null when unset or bac is zero`() {
        assertThat(SessionTimeFormatting.estimatedSoberTimeMin(-1, 0.10)).isNull()
        assertThat(SessionTimeFormatting.estimatedSoberTimeMin(60, 0.0)).isNull()
    }

    @Test
    fun `clock time formats 12 and 24 hour styles`() {
        assertThat(SessionTimeFormatting.formatClockTime(1260, false)).isEqualTo("9:00 PM")
        assertThat(SessionTimeFormatting.formatClockTime(60, false)).isEqualTo("1:00 AM")
        assertThat(SessionTimeFormatting.formatClockTime(0, false)).isEqualTo("12:00 AM")
        assertThat(SessionTimeFormatting.formatClockTime(720, false)).isEqualTo("12:00 PM")
        assertThat(SessionTimeFormatting.formatClockTime(1260, true)).isEqualTo("21:00")
        assertThat(SessionTimeFormatting.formatClockTime(-1, false)).isEmpty()
    }
}
