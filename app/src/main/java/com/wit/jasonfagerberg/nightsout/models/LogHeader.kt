package com.wit.jasonfagerberg.nightsout.models

import com.wit.jasonfagerberg.nightsout.utils.Converter
import java.text.DateFormatSymbols
import java.util.Locale

/**
 * A logged session for one day.
 *
 * [date] is an 8-digit key whose month segment is zero-based `Calendar.MONTH`
 * (January is `00`, December is `11`), matching the keys stored in the log
 * tables; see `LogDateKeys`. [month] therefore holds that zero-based value.
 */
class LogHeader(val date: Int, val bac: Double = 0.0, val duration: Double = 0.0) {
    private val converter = Converter()
    private val durationHoursMinuets = converter.decimalTimeToHoursAndMinuets(duration)
    private val durationHours = durationHoursMinuets.first
    private val durationMinuets = durationHoursMinuets.second

    val year = Integer.parseInt(date.toString().substring(0, 4))
    val month = Integer.parseInt(date.toString().substring(4, 6))
    val day = Integer.parseInt(date.toString().substring(6, 8))

    init {
        require(month in 0..11) { "month segment must be 0..11 (Calendar.MONTH), was $month" }
    }

    val monthName = DateFormatSymbols(Locale.getDefault()).months[month]
    var durationString: String = "$durationHours:$durationMinuets"
    val dateString: String

    init {
        val locale = Locale.getDefault()
        val suffix: String = when {
            day in 11..13 -> "th"
            day % 10 == 1 -> "st"
            day % 10 == 2 -> "nd"
            day % 10 == 3 -> "rd"
            else -> "th"
        }
        dateString = if (locale != Locale.US) "$day$suffix of $monthName" else "$monthName $day$suffix"

        if (durationMinuets < 10) durationString = "$durationHours:0$durationMinuets"
    }

    override fun equals(other: Any?): Boolean {
        return date == (other as LogHeader).date
    }

    override fun hashCode(): Int {
        return date.hashCode()
    }

    override fun toString(): String {
        return "$dateString bac: $bac duration: $durationString"
    }
}
