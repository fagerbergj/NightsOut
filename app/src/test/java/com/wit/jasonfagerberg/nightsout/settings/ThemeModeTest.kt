package com.wit.jasonfagerberg.nightsout.settings

import com.wit.jasonfagerberg.nightsout.R
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `stored mode wins over the legacy theme resource`() {
        assertEquals(ThemeMode.LIGHT, themeModeFromStored("light", R.style.DarkAppTheme))
        assertEquals(ThemeMode.DARK, themeModeFromStored("dark", R.style.AppTheme))
        assertEquals(ThemeMode.SYSTEM, themeModeFromStored("system", R.style.AppTheme))
    }

    @Test
    fun `unset mode falls back to the legacy theme resource`() {
        assertEquals(ThemeMode.DARK, themeModeFromStored("", R.style.DarkAppTheme))
        assertEquals(ThemeMode.LIGHT, themeModeFromStored("", R.style.AppTheme))
        assertEquals(ThemeMode.LIGHT, themeModeFromStored("unknown", 0))
    }

    @Test
    fun `system mode follows the OS, explicit modes do not`() {
        assertEquals(true, isDarkForMode(ThemeMode.SYSTEM, true))
        assertEquals(false, isDarkForMode(ThemeMode.SYSTEM, false))
        assertEquals(true, isDarkForMode(ThemeMode.DARK, false))
        assertEquals(false, isDarkForMode(ThemeMode.LIGHT, true))
    }

    @Test
    fun `stored values and legacy resources round-trip`() {
        assertEquals("light", ThemeMode.LIGHT.toStoredValue())
        assertEquals("dark", ThemeMode.DARK.toStoredValue())
        assertEquals("system", ThemeMode.SYSTEM.toStoredValue())
        assertEquals(R.style.DarkAppTheme, ThemeMode.DARK.toLegacyThemeRes())
        assertEquals(R.style.AppTheme, ThemeMode.LIGHT.toLegacyThemeRes())
        assertEquals(R.style.AppTheme, ThemeMode.SYSTEM.toLegacyThemeRes())
    }
}
