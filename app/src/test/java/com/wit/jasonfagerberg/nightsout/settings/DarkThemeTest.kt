package com.wit.jasonfagerberg.nightsout.settings

import com.wit.jasonfagerberg.nightsout.R
import org.junit.Assert.assertEquals
import org.junit.Test

class DarkThemeTest {

    @Test
    fun darkAppThemeIsDark() {
        assertEquals(true, activeThemeIsDark(R.style.DarkAppTheme))
    }

    @Test
    fun lightAppThemeIsNotDark() {
        assertEquals(false, activeThemeIsDark(R.style.AppTheme))
    }

    @Test
    fun unknownStyleIsNotDark() {
        assertEquals(false, activeThemeIsDark(0))
    }
}
