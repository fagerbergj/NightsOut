package com.wit.jasonfagerberg.nightsout.settings

import com.wit.jasonfagerberg.nightsout.R

/** User-chosen appearance. `SYSTEM` follows the OS; the other two are explicit. */
enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

/**
 * Resolves the stored `active_theme_mode` value, falling back to the legacy
 * `activeTheme` style resource when the mode was never set (existing users).
 */
fun themeModeFromStored(mode: String, legacyThemeRes: Int): ThemeMode = when (mode) {
    "light" -> ThemeMode.LIGHT
    "dark" -> ThemeMode.DARK
    "system" -> ThemeMode.SYSTEM
    else -> if (activeThemeIsDark(legacyThemeRes)) ThemeMode.DARK else ThemeMode.LIGHT
}

fun isDarkForMode(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> systemDark
}

fun ThemeMode.toStoredValue(): String = when (this) {
    ThemeMode.LIGHT -> "light"
    ThemeMode.DARK -> "dark"
    ThemeMode.SYSTEM -> "system"
}

/** Legacy style resource kept in sync so non-Compose entry points see the same choice. */
fun ThemeMode.toLegacyThemeRes(): Int = when (this) {
    ThemeMode.DARK -> R.style.DarkAppTheme
    else -> R.style.AppTheme
}
