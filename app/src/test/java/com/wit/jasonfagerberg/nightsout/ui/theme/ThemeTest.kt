package com.wit.jasonfagerberg.nightsout.ui.theme

import com.wit.jasonfagerberg.nightsout.home.BacState
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {

    @Test
    fun lightBacStatesMapToSemanticTokens() {
        val colors = LightNightsOutColors
        assertEquals(colors.sober, BacState.Sober.semanticColor(colors))
        assertEquals(colors.low, BacState.Tipsy.semanticColor(colors))
        assertEquals(colors.moderate, BacState.Drunk.semanticColor(colors))
        assertEquals(colors.overLimit, BacState.ShitFaced.semanticColor(colors))
        assertEquals(colors.overLimit, BacState.InDanger.semanticColor(colors))
        assertEquals(colors.overLimit, BacState.Dead.semanticColor(colors))
    }

    @Test
    fun darkBacStatesMapToSemanticTokens() {
        val colors = DarkNightsOutColors
        assertEquals(colors.sober, BacState.Sober.semanticColor(colors))
        assertEquals(colors.low, BacState.Tipsy.semanticColor(colors))
        assertEquals(colors.moderate, BacState.Drunk.semanticColor(colors))
        assertEquals(colors.overLimit, BacState.ShitFaced.semanticColor(colors))
        assertEquals(colors.overLimit, BacState.InDanger.semanticColor(colors))
        assertEquals(colors.overLimit, BacState.Dead.semanticColor(colors))
    }

    @Test
    fun lightAndDarkSemanticTokensDiffer() {
        assertEquals(false, LightNightsOutColors.sober == DarkNightsOutColors.sober)
        assertEquals(false, LightNightsOutColors.low == DarkNightsOutColors.low)
        assertEquals(false, LightNightsOutColors.moderate == DarkNightsOutColors.moderate)
        assertEquals(false, LightNightsOutColors.overLimit == DarkNightsOutColors.overLimit)
    }
}
