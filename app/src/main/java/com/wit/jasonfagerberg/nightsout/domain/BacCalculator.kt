package com.wit.jasonfagerberg.nightsout.domain

/**
 * Widmark BAC formula, imperial due to better floating point accuracy.
 * Pure Kotlin: callers normalize units with Converter before calling.
 */
object BacCalculator {
    private const val ALCOHOL_OZ_TO_BAC = 5.14
    private const val R_MALE = 0.73
    private const val R_FEMALE = 0.66
    // Shared with the BAC info dialog's time-to-sober estimate.
    const val BAC_DECAY_PER_HOUR = 0.015
    const val SOBER_THRESHOLD = 0.04
    private const val MINUTES_IN_DAY = 1440

    class Drink(val volumeFluidOz: Double, val abvPercent: Double)

    /**
     * A missing, zero, negative, or non-finite weight (e.g. an unconfigured
     * profile on fresh install) yields 0.0, never NaN or Infinity.
     */
    fun calculate(drinks: List<Drink>, weightLbs: Double, male: Boolean,
                  startTimeMin: Int, endTimeMin: Int): Double {
        if (!weightLbs.isFinite() || weightLbs <= 0.0) return 0.0
        val r = if (male) R_MALE else R_FEMALE
        val instantBac = (alcoholOz(drinks) * ALCOHOL_OZ_TO_BAC) / (weightLbs * r)
        val bac = instantBac - (hoursElapsed(startTimeMin, endTimeMin) * BAC_DECAY_PER_HOUR)
        return if (!bac.isFinite() || bac < 0.0) 0.0 else bac
    }

    // total pure alcohol in fl oz across all drinks
    fun alcoholOz(drinks: List<Drink>): Double {
        var total = 0.0
        for (drink in drinks) {
            total += drink.volumeFluidOz * (drink.abvPercent / 100)
        }
        return total
    }

    // hours until BAC decays to the 0.04 sober threshold; zero when already below it
    fun hoursToSober(bac: Double): Double =
        if (bac <= SOBER_THRESHOLD) 0.0 else (bac - SOBER_THRESHOLD) / BAC_DECAY_PER_HOUR

    // wraps past midnight when end precedes start
    fun hoursElapsed(startTimeMin: Int, endTimeMin: Int): Double {
        return if (endTimeMin < startTimeMin) ((endTimeMin + MINUTES_IN_DAY) - startTimeMin) / 60.0
        else (endTimeMin - startTimeMin) / 60.0
    }
}
