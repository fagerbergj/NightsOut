package com.wit.jasonfagerberg.nightsout.models

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class LogHeaderTest {

    @Test
    fun `date string returns correct value for US locale`() {
        Locale.setDefault(Locale.US)
        assertThat(LogHeader(date = 20190005, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 5th")
        assertThat(LogHeader(date = 20190105, bac = 15.0, duration = 112.0).dateString).isEqualTo("February 5th")
        assertThat(LogHeader(date = 20190205, bac = 15.0, duration = 112.0).dateString).isEqualTo("March 5th")
        assertThat(LogHeader(date = 20190305, bac = 15.0, duration = 112.0).dateString).isEqualTo("April 5th")
        assertThat(LogHeader(date = 20190405, bac = 15.0, duration = 112.0).dateString).isEqualTo("May 5th")
        assertThat(LogHeader(date = 20190505, bac = 15.0, duration = 112.0).dateString).isEqualTo("June 5th")
        assertThat(LogHeader(date = 20190605, bac = 15.0, duration = 112.0).dateString).isEqualTo("July 5th")
        assertThat(LogHeader(date = 20190705, bac = 15.0, duration = 112.0).dateString).isEqualTo("August 5th")
        assertThat(LogHeader(date = 20190802, bac = 15.0, duration = 112.0).dateString).isEqualTo("September 2nd")
        assertThat(LogHeader(date = 20190901, bac = 15.0, duration = 112.0).dateString).isEqualTo("October 1st")
        assertThat(LogHeader(date = 20191012, bac = 15.0, duration = 112.0).dateString).isEqualTo("November 12th")
    }

    @Test
    fun `date string returns correct value for other locale`() {
        Locale.setDefault(Locale.UK)
        assertThat(LogHeader(date = 20190005, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of January")
        assertThat(LogHeader(date = 20190105, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of February")
        assertThat(LogHeader(date = 20190205, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of March")
        assertThat(LogHeader(date = 20190305, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of April")
        assertThat(LogHeader(date = 20190405, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of May")
        assertThat(LogHeader(date = 20190505, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of June")
        assertThat(LogHeader(date = 20190605, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of July")
        assertThat(LogHeader(date = 20190705, bac = 15.0, duration = 112.0).dateString).isEqualTo("5th of August")
        assertThat(LogHeader(date = 20190802, bac = 15.0, duration = 112.0).dateString).isEqualTo("2nd of September")
        assertThat(LogHeader(date = 20190901, bac = 15.0, duration = 112.0).dateString).isEqualTo("1st of October")
        assertThat(LogHeader(date = 20191012, bac = 15.0, duration = 112.0).dateString).isEqualTo("12th of November")
    }

    @Test
    fun `january 2027 pin uses zero based month for January`() {
        Locale.setDefault(Locale.US)
        val header = LogHeader(date = 20270001, bac = 15.0, duration = 112.0)
        assertThat(header.year).isEqualTo(2027)
        assertThat(header.month).isEqualTo(0)
        assertThat(header.month).isEqualTo(Calendar.JANUARY)
        assertThat(header.day).isEqualTo(1)
        assertThat(header.monthName).isEqualTo("January")
        assertThat(header.dateString).isEqualTo("January 1st")
    }

    @Test
    fun `december 2027 pin uses zero based month eleven`() {
        Locale.setDefault(Locale.US)
        val header = LogHeader(date = 20271131, bac = 15.0, duration = 112.0)
        assertThat(header.month).isEqualTo(11)
        assertThat(header.month).isEqualTo(Calendar.DECEMBER)
        assertThat(header.monthName).isEqualTo("December")
        assertThat(header.dateString).isEqualTo("December 31st")
    }

    @Test
    fun `out of range month segment throws`() {
        assertThatThrownBy { LogHeader(date = 20271201) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `duration string`() {
        assertThat(LogHeader(date = 20190005, bac = 15.0, duration = 10.25).durationString).isEqualTo("10:15")
    }

    @Test
    fun `duration string with padded 0s`() {
        assertThat(LogHeader(date = 20190005, bac = 15.0, duration = 1.05).durationString).isEqualTo("1:03")
    }

    @Test
    fun `date string ordinal suffix edge cases for 11th 12th 13th and 21st 22nd 23rd`() {
        Locale.setDefault(Locale.US)
        assertThat(LogHeader(date = 20190011, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 11th")
        assertThat(LogHeader(date = 20190012, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 12th")
        assertThat(LogHeader(date = 20190013, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 13th")
        assertThat(LogHeader(date = 20190021, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 21st")
        assertThat(LogHeader(date = 20190022, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 22nd")
        assertThat(LogHeader(date = 20190023, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 23rd")
        assertThat(LogHeader(date = 20190031, bac = 15.0, duration = 112.0).dateString).isEqualTo("January 31st")
    }
}
