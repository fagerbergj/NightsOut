package com.wit.jasonfagerberg.nightsout.home

import com.wit.jasonfagerberg.nightsout.domain.BacCalculator
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure session-time formatting for Home. Times are minutes since midnight;
 * `-1` means unset. Kept Android-free so the wrap-past-midnight and unset
 * cases are covered by JVM unit tests.
 */
object SessionTimeFormatting {
    const val UNSET: Int = -1
    private const val MINUTES_IN_DAY: Int = 1440
    private const val MINUTES_PER_HOUR: Int = 60
    private const val MINUTES_PER_HOUR_D: Double = 60.0
    private const val NOON_HOUR: Int = 12
    private const val SINGLE_DIGIT_THRESHOLD: Int = 10

    /** "4 h 0 min" for a start/end pair, or null when either time is unset. */
    fun formatSessionDuration(startTimeMin: Int, endTimeMin: Int): String? {
        if (startTimeMin == UNSET || endTimeMin == UNSET) return null
        val totalMinutes = (BacCalculator.hoursElapsed(startTimeMin, endTimeMin) * MINUTES_PER_HOUR_D).roundToInt()
        return String.format(
            Locale.US, "%d h %d min",
            totalMinutes / MINUTES_PER_HOUR, totalMinutes % MINUTES_PER_HOUR
        )
    }

    /**
     * Clock time (minutes since midnight) at which BAC reaches the sober
     * threshold, counting forward from [endTimeMin] and wrapping past
     * midnight. Null when there is no end time or BAC is already zero.
     */
    fun estimatedSoberTimeMin(endTimeMin: Int, bac: Double): Int? {
        if (endTimeMin == UNSET || bac <= 0.0) return null
        // nearest minute: (bac - 0.04) / 0.015 carries floating-point noise
        // (e.g. 4.000000000000001 h) that a ceil would turn into an extra minute
        val minutes = (BacCalculator.hoursToSober(bac) * MINUTES_PER_HOUR_D).roundToInt()
        return (endTimeMin + minutes) % MINUTES_IN_DAY
    }

    /** "9:00 PM" / "21:00", mirroring `Converter.timeToString(min, use24HourTime)`. */
    fun formatClockTime(timeMin: Int, use24HourTime: Boolean): String {
        if (timeMin == UNSET) return ""
        var hour = timeMin / MINUTES_PER_HOUR
        val period: String
        if (hour >= NOON_HOUR && !use24HourTime) {
            hour -= NOON_HOUR
            period = "PM"
        } else if (!use24HourTime) {
            period = "AM"
        } else {
            period = ""
        }
        if (hour == 0 && !use24HourTime) hour = NOON_HOUR
        val minute = timeMin % MINUTES_PER_HOUR
        val displayMinute = if (minute < SINGLE_DIGIT_THRESHOLD) "0$minute" else minute.toString()
        return if (period.isEmpty()) "$hour:$displayMinute" else "$hour:$displayMinute $period"
    }
}
