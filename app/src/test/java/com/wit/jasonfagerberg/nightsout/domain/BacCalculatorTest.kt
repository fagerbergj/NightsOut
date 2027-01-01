package com.wit.jasonfagerberg.nightsout.domain

import com.wit.jasonfagerberg.nightsout.domain.BacCalculator.Drink
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.Test

class BacCalculatorTest {

    // 12 oz beer at 5% -> 0.6 fl oz pure alcohol; 180 lbs male -> 131.4
    // 0.6 * 5.14 / 131.4 = 0.02347031963...
    @Test
    fun `single drink matches hand-computed Widmark reference value`() {
        val drinks = listOf(Drink(12.0, 5.0))

        assertThat(BacCalculator.calculate(drinks, 180.0, true, 780, 780))
                .isCloseTo(0.0234703196, within(1e-9))
        // female: 180 * 0.66 = 118.8 -> 3.084 / 118.8 = 0.02595959595...
        assertThat(BacCalculator.calculate(drinks, 180.0, false, 780, 780))
                .isCloseTo(0.0259595960, within(1e-9))
    }

    // beer 0.6 + wine 5oz@12% 0.6 + shot 1.5oz@40% 0.6 = 1.8 fl oz
    // 1.8 * 5.14 / 131.4 = 0.07041095890...
    @Test
    fun `multiple drinks accumulate alcohol`() {
        val drinks = listOf(Drink(12.0, 5.0), Drink(5.0, 12.0), Drink(1.5, 40.0))

        assertThat(BacCalculator.calculate(drinks, 180.0, true, 780, 780))
                .isCloseTo(0.0704109589, within(1e-9))
    }

    // 4 beers -> 2.4 fl oz -> instant 0.09388127853...; 2h decay = 0.03
    @Test
    fun `bac decays 0 point 015 per hour elapsed`() {
        val drinks = listOf(Drink(48.0, 5.0))

        assertThat(BacCalculator.calculate(drinks, 180.0, true, 780, 900))
                .isCloseTo(0.0638812785, within(1e-9))
    }

    // The dialog's time-to-sober uses these same public constants, so a
    // change here must move both the calculator and the estimate together.
    @Test
    fun `decay and sober constants are the shared values`() {
        assertThat(BacCalculator.BAC_DECAY_PER_HOUR).isEqualTo(0.015)
        assertThat(BacCalculator.SOBER_THRESHOLD).isEqualTo(0.04)
        val drinks = listOf(Drink(48.0, 5.0))
        val atStart = BacCalculator.calculate(drinks, 180.0, true, 780, 780)
        val afterOneHour = BacCalculator.calculate(drinks, 180.0, true, 780, 840)
        assertThat(atStart - afterOneHour).isCloseTo(BacCalculator.BAC_DECAY_PER_HOUR, within(1e-9))
    }

    @Test
    fun `bac clamps to zero when decay exceeds instant bac`() {
        val drinks = listOf(Drink(12.0, 5.0))

        // 0.0234703... - 2 * 0.015 < 0
        assertThat(BacCalculator.calculate(drinks, 180.0, true, 780, 900)).isEqualTo(0.0)
    }

    @Test
    fun `end time before start time wraps past midnight`() {
        val drinks = listOf(Drink(48.0, 5.0))

        assertThat(BacCalculator.hoursElapsed(1380, 60)).isEqualTo(2.0)
        assertThat(BacCalculator.hoursElapsed(60, 1380)).isEqualTo(22.0)
        // 23:00 -> 01:00 is 2h: same as the decay case above
        assertThat(BacCalculator.calculate(drinks, 180.0, true, 1380, 60))
                .isCloseTo(0.0638812785, within(1e-9))
    }

    @Test
    fun `hoursToSober is zero at or below the sober threshold`() {
        assertThat(BacCalculator.hoursToSober(0.0)).isEqualTo(0.0)
        assertThat(BacCalculator.hoursToSober(0.04)).isEqualTo(0.0)
        assertThat(BacCalculator.hoursToSober(0.03)).isEqualTo(0.0)
    }

    @Test
    fun `hoursToSober decays at point 015 per hour above the threshold`() {
        // (0.10 - 0.04) / 0.015 = 4.0; (0.085 - 0.04) / 0.015 = 3.0
        assertThat(BacCalculator.hoursToSober(0.10)).isCloseTo(4.0, within(1e-9))
        assertThat(BacCalculator.hoursToSober(0.085)).isCloseTo(3.0, within(1e-9))
    }

    // fresh install: unset weight must read 0.0, never NaN or Infinity
    @Test
    fun `zero weight with drinks yields zero`() {
        val drinks = listOf(Drink(12.0, 5.0))

        assertThat(BacCalculator.calculate(drinks, 0.0, true, 780, 780)).isEqualTo(0.0)
    }

    @Test
    fun `zero weight with no drinks yields zero`() {
        assertThat(BacCalculator.calculate(emptyList(), 0.0, true, 780, 780)).isEqualTo(0.0)
    }

    @Test
    fun `non-finite or negative weight yields zero`() {
        val drinks = listOf(Drink(12.0, 5.0))

        assertThat(BacCalculator.calculate(drinks, Double.NaN, true, 780, 780)).isEqualTo(0.0)
        assertThat(BacCalculator.calculate(drinks, Double.POSITIVE_INFINITY, true, 780, 780)).isEqualTo(0.0)
        assertThat(BacCalculator.calculate(drinks, Double.NEGATIVE_INFINITY, true, 780, 780)).isEqualTo(0.0)
        assertThat(BacCalculator.calculate(drinks, -180.0, true, 780, 780)).isEqualTo(0.0)
    }

    @Test
    fun `empty drink list with a valid weight yields zero`() {
        assertThat(BacCalculator.calculate(emptyList(), 180.0, true, 780, 780)).isEqualTo(0.0)
        assertThat(BacCalculator.calculate(emptyList(), 180.0, false, 780, 900)).isEqualTo(0.0)
    }
}
