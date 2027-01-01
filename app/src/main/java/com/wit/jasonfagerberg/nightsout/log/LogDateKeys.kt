package com.wit.jasonfagerberg.nightsout.log

import com.wit.jasonfagerberg.nightsout.models.LogHeader
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

/**
 * Date keys used by the log tables.
 *
 * The canonical key is an 8-digit integer: the 4-digit year, the 2-digit
 * [Calendar.MONTH] month (0-indexed, so January is `00` and December is `11`),
 * and the 2-digit day of month. For example, January 1, 2027 is `20270001`.
 * This matches the keys already stored in `log.date` and `log_drink.log_date`
 * (see `Converter.currentDateTo8DigitString`) and must not be changed to a
 * 1-indexed month without migrating existing rows.
 *
 * All month parameters in this object are zero-based `Calendar.MONTH` values;
 * name them `monthZeroBased` at call sites so the convention stays explicit.
 */
object LogDateKeys {

    private const val YEAR_FACTOR = 10000
    private const val MONTH_FACTOR = 100

    /** A parsed date key: [monthZeroBased] is a zero-based `Calendar.MONTH` value. */
    data class Parts(val year: Int, val monthZeroBased: Int, val day: Int)

    fun todayKey(calendar: Calendar = Calendar.getInstance()): Int =
        fromParts(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

    @Suppress("MagicNumber")
    fun fromParts(year: Int, monthZeroBased: Int, day: Int): Int {
        require(monthZeroBased in Calendar.JANUARY..Calendar.DECEMBER) {
            "monthZeroBased must be in 0..11 (Calendar.MONTH), was $monthZeroBased"
        }
        require(day in 1..31) { "day must be in 1..31, was $day" }
        return year * YEAR_FACTOR + monthZeroBased * MONTH_FACTOR + day
    }

    @Suppress("MagicNumber")
    fun parse(date: Int): Parts {
        val digits = date.toString().padStart(8, '0')
        require(digits.length == 8) { "date key must have 8 digits, was $date" }
        val parts = Parts(
            year = digits.substring(0, 4).toInt(),
            monthZeroBased = digits.substring(4, 6).toInt(),
            day = digits.substring(6, 8).toInt()
        )
        require(parts.monthZeroBased in Calendar.JANUARY..Calendar.DECEMBER) {
            "month segment must be 0..11 (Calendar.MONTH), was ${parts.monthZeroBased}"
        }
        require(parts.day in 1..31) { "day segment must be in 1..31, was ${parts.day}" }
        return parts
    }

    fun toCalendar(date: Int): Calendar {
        val parts = parse(date)
        val calendar = Calendar.getInstance()
        calendar.clear()
        calendar.set(parts.year, parts.monthZeroBased, parts.day)
        return calendar
    }

    fun addDays(date: Int, delta: Int): Int {
        val calendar = toCalendar(date)
        calendar.add(Calendar.DAY_OF_YEAR, delta)
        return fromParts(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Returns the (year, monthZeroBased) [delta] months away from the given month. */
    @Suppress("MagicNumber")
    fun shiftMonth(year: Int, monthZeroBased: Int, delta: Int): Pair<Int, Int> {
        require(monthZeroBased in Calendar.JANUARY..Calendar.DECEMBER) {
            "monthZeroBased must be in 0..11 (Calendar.MONTH), was $monthZeroBased"
        }
        val totalMonths = year * 12 + monthZeroBased + delta
        return Math.floorDiv(totalMonths, 12) to Math.floorMod(totalMonths, 12)
    }

    @Suppress("MagicNumber")
    /**
     * English-or-locale weekday name for [date], e.g. `"Friday"`.
     * `DateFormatSymbols.weekdays` is indexed by `Calendar.DAY_OF_WEEK`
     * (Sunday = 1 through Saturday = 7), not by a zero-based index.
     */
    fun weekdayName(date: Int, locale: Locale = Locale.getDefault()): String =
        DateFormatSymbols(locale).weekdays[toCalendar(date).get(Calendar.DAY_OF_WEEK)]

    /** Selected-day heading, e.g. `"Friday, January 1st"`, in the default locale. */
    fun selectedDayLabel(date: Int): String =
        "${weekdayName(date)}, ${LogHeader(date).dateString}"

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        require(monthZeroBased in Calendar.JANUARY..Calendar.DECEMBER) {
            "monthZeroBased must be in 0..11 (Calendar.MONTH), was $monthZeroBased"
        }
        val calendar = Calendar.getInstance()
        calendar.clear()
        calendar.set(year, monthZeroBased, 1)
        return calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
}
