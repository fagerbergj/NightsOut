package com.wit.jasonfagerberg.nightsout.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    app: Application,
    private val repository: SettingsRepository
) : AndroidViewModel(app) {

    val showBacNotification: StateFlow<Boolean> = repository.showBacNotification
        .onStart { emit(false) }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val showDarkMode: StateFlow<Boolean> = repository.activeTheme
        .map { activeThemeIsDark(it) }
        .onStart { emit(false) }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val themeMode: StateFlow<ThemeMode> = combine(repository.activeThemeMode, repository.activeTheme) { mode, legacy ->
        themeModeFromStored(mode, legacy)
    }
        .onStart { emit(ThemeMode.LIGHT) }
        .stateIn(viewModelScope, SharingStarted.Lazily, ThemeMode.LIGHT)

    val use24HourTime: StateFlow<Boolean> = repository.use24HourTime
        .onStart { emit(false) }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    suspend fun isProfileInit(): Boolean = repository.profileInit.first()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setActiveThemeMode(mode.toStoredValue())
            repository.setActiveTheme(mode.toLegacyThemeRes())
        }
    }

    fun toggleDarkTheme(toggledOn: Boolean) {
        setThemeMode(if (toggledOn) ThemeMode.DARK else ThemeMode.LIGHT)
    }
}
