package com.wit.jasonfagerberg.nightsout.log.ui

import android.database.SQLException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wit.jasonfagerberg.nightsout.database.NightsOutRepository
import com.wit.jasonfagerberg.nightsout.log.LogDateKeys
import com.wit.jasonfagerberg.nightsout.models.Drink
import com.wit.jasonfagerberg.nightsout.models.LogHeader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "LogViewModel"

data class LogUiState(
    val selectedDate: Int = LogDateKeys.todayKey(),
    val viewYear: Int = LogDateKeys.parse(LogDateKeys.todayKey()).year,
    val viewMonthZeroBased: Int = LogDateKeys.parse(LogDateKeys.todayKey()).monthZeroBased,
    val headers: List<LogHeader> = emptyList(),
    val drinks: List<Drink> = emptyList(),
    val isLoading: Boolean = false,
    // Header load failure: the whole Log screen is unusable, so this is global.
    val loadError: Boolean = false,
    // Drinks-only failure for the selected day: scoped to the list area, with retry.
    val drinksLoadError: Boolean = false
) {
    /** Header for the selected day, or null when nothing was logged that day. */
    val selectedHeader: LogHeader?
        get() = headers.firstOrNull { it.date == selectedDate }

    /** Dates with a logged session; drives the calendar dot indicators. */
    val loggedDates: Set<Int>
        get() = headers.map { it.date }.toSet()
}

class LogViewModel(
    private val repository: NightsOutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LogUiState())
    val uiState: StateFlow<LogUiState> = _uiState.asStateFlow()

    init {
        loadHeadersAndDrinks()
    }

    /** Selects a day and loads its drinks; the displayed month follows the selection. */
    fun selectDate(date: Int) {
        val parts = LogDateKeys.parse(date)
        if (date == _uiState.value.selectedDate) {
            // Already selected (e.g. tapped as an adjacent-month cell): only
            // sync the displayed month, do not reload the drinks.
            _uiState.update { it.copy(viewYear = parts.year, viewMonthZeroBased = parts.monthZeroBased) }
            return
        }
        _uiState.update {
            it.copy(
                selectedDate = date,
                viewYear = parts.year,
                viewMonthZeroBased = parts.monthZeroBased,
                drinks = emptyList(),
                isLoading = true,
                drinksLoadError = false
            )
        }
        loadDrinks(date)
    }

    /** Retries the initial header load after a global header-load failure. */
    fun retryLoad() {
        _uiState.update { it.copy(loadError = false, isLoading = true) }
        loadHeadersAndDrinks()
    }

    /** Reloads headers and the selected day's drinks, e.g. when re-entering the Log tab after logging on Home. */
    fun refreshLogs() {
        loadHeadersAndDrinks()
    }

    /** Retries loading the selected day's drinks after a scoped drink-load failure. */
    fun retryLoadDrinks() {
        _uiState.update { it.copy(drinksLoadError = false, isLoading = true) }
        loadDrinks(_uiState.value.selectedDate)
    }

    /** Moves the selection by [delta] days, syncing the displayed month on rollover. */
    fun moveDay(delta: Int) {
        selectDate(LogDateKeys.addDays(_uiState.value.selectedDate, delta))
    }

    /** Shifts only the displayed month; the selected day stays put. */
    fun shiftViewMonth(delta: Int) {
        val (year, monthZeroBased) = LogDateKeys.shiftMonth(
            _uiState.value.viewYear,
            _uiState.value.viewMonthZeroBased,
            delta
        )
        _uiState.update { it.copy(viewYear = year, viewMonthZeroBased = monthZeroBased) }
    }

    private fun loadHeadersAndDrinks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val headers = repository.pullLogHeaders()
                _uiState.update { it.copy(headers = headers, loadError = false) }
                loadDrinks(_uiState.value.selectedDate)
            } catch (e: SQLException) {
                Log.e(TAG, "Failed to load log headers", e)
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Failed to load log headers", e)
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }

    private fun loadDrinks(date: Int) {
        viewModelScope.launch {
            try {
                val drinks = repository.getLoggedDrinks(date)
                // A newer selection may have superseded this load; never overwrite it.
                if (_uiState.value.selectedDate == date) {
                    _uiState.update { it.copy(drinks = drinks, isLoading = false, drinksLoadError = false) }
                }
            } catch (e: SQLException) {
                Log.e(TAG, "Failed to load drinks for $date", e)
                if (_uiState.value.selectedDate == date) {
                    _uiState.update { it.copy(isLoading = false, drinksLoadError = true) }
                }
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Failed to load drinks for $date", e)
                if (_uiState.value.selectedDate == date) {
                    _uiState.update { it.copy(isLoading = false, drinksLoadError = true) }
                }
            }
        }
    }
}
