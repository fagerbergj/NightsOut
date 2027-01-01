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

    // The resolution the legacy activities (Add Drink, Manage DB, Settings)
    // now perform: stored mode + legacy resource + OS flag -> darkness.
    @Test
    fun `legacy activities resolve darkness from stored mode and OS`() {
        fun resolvedDark(stored: String, legacy: Int, systemDark: Boolean): Boolean =
            isDarkForMode(themeModeFromStored(stored, legacy), systemDark)

        // System on a dark OS is dark even though the legacy key is the light style
        assertEquals(true, resolvedDark("system", R.style.AppTheme, true))
        assertEquals(false, resolvedDark("system", R.style.AppTheme, false))
        // A stored explicit mode overrides both the legacy key and the OS
        assertEquals(true, resolvedDark("dark", R.style.AppTheme, false))
        assertEquals(false, resolvedDark("light", R.style.DarkAppTheme, true))
        // Unset falls back to the legacy key, ignoring the OS
        assertEquals(true, resolvedDark("", R.style.DarkAppTheme, false))
        assertEquals(false, resolvedDark("", R.style.AppTheme, true))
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
