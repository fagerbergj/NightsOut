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

/**
 * Persists this mode by writing both the mode key and the legacy style
 * resource. Every writer must go through here: [themeModeFromStored] gives
 * the mode key precedence, so writing only the legacy key reverts.
 */
suspend fun ThemeMode.applyTo(repository: SettingsRepository) {
    repository.setActiveThemeMode(toStoredValue())
    repository.setActiveTheme(toLegacyThemeRes())
}

/**
 * Legacy style resource written alongside the mode. SYSTEM maps to the light
 * style here; readers that only look at this key cannot express System, so
 * they must resolve via [themeModeFromStored] and [isDarkForMode] instead.
 */
fun ThemeMode.toLegacyThemeRes(): Int = when (this) {
    ThemeMode.DARK -> R.style.DarkAppTheme
    else -> R.style.AppTheme
}
