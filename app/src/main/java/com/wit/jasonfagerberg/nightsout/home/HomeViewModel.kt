package com.wit.jasonfagerberg.nightsout.home

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.addDrink.AddDrinkActivity
import com.wit.jasonfagerberg.nightsout.constants.Constants
import com.wit.jasonfagerberg.nightsout.database.NightsOutRepository
import com.wit.jasonfagerberg.nightsout.dialogs.SimpleDialog
import com.wit.jasonfagerberg.nightsout.domain.BacCalculator
import com.wit.jasonfagerberg.nightsout.models.Drink
import com.wit.jasonfagerberg.nightsout.settings.SettingsRepository
import com.wit.jasonfagerberg.nightsout.utils.Converter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "HomeViewModel"

data class TimeSettings(
    val startTimeMin: Int,
    val endTimeMin: Int,
    val use24HourTime: Boolean
)

sealed interface BacState {
    data object Sober : BacState
    data object Tipsy : BacState
    data object Drunk : BacState
    data object ShitFaced : BacState
    data object InDanger : BacState
    data object Dead : BacState
}

data class HomeUiState(
    val drinks: List<Drink> = emptyList(),
    val bacState: BacState = BacState.Sober,
    val bacValue: Double = 0.0,
    val timeSettings: TimeSettings = TimeSettings(-1, -1, false),
    val standardDrinksConsumed: Double = 0.0,
    val drinkingDuration: Double = 0.0,
    val sessionDurationText: String? = null,
    val estimatedSoberText: String? = null,
    // true once a saved profile has a usable weight; drives the Home setup prompt
    val isProfileConfigured: Boolean = false,
    // set once if the initial repository load throws; surfaced as a toast, never cleared back
    val loadError: Boolean = false
)

class HomeViewModel(
    private val repository: NightsOutRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    // Mirrors the saved profile; an unconfigured profile keeps weight 0.0,
    // which BacCalculator maps to 0.0 instead of NaN.
    private var profileSex: Boolean = true
    private var profileWeight: Double = 0.0
    private var profileWeightMeasurement: String = "lbs"
    private var profileInit: Boolean = false

    private val _initialLoadComplete = MutableStateFlow(false)
    val initialLoadComplete: StateFlow<Boolean> = _initialLoadComplete

    init {
        refreshCurrentSession()
        // hydrate time settings and profile from SettingsRepository so BAC uses
        // the saved weight/sex and time picks survive process restarts
        viewModelScope.launch {
            settingsRepository.startTimeMin.collect { v -> withTimeSettings(startTimeMin = v) }
        }
        viewModelScope.launch {
            settingsRepository.endTimeMin.collect { v -> withTimeSettings(endTimeMin = v) }
        }
        viewModelScope.launch {
            settingsRepository.use24HourTime.collect { v -> withTimeSettings(use24HourTime = v) }
        }
        viewModelScope.launch {
            settingsRepository.profileSex.collect { v ->
                profileSex = v
                _uiState.value = enriched(_uiState.value)
            }
        }
        viewModelScope.launch {
            settingsRepository.profileWeight.collect { v ->
                profileWeight = v.toDouble()
                _uiState.value = enriched(_uiState.value)
            }
        }
        viewModelScope.launch {
            settingsRepository.profileWeightMeasurement.collect { v ->
                if (v in listOf("kg", "lbs")) {
                    profileWeightMeasurement = v
                    _uiState.value = enriched(_uiState.value)
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.profileInit.collect { v ->
                profileInit = v
                _uiState.value = enriched(_uiState.value)
            }
        }
    }

    /** Reloads tonight's session from the repository; safe to call on every Home entry. */
    fun refreshCurrentSession() {
        viewModelScope.launch {
            try {
                applyLoadedDrinks(repository.pullCurrentSessionDrinks())
                _existingHeaders = repository.pullLogHeaders().toMutableList()
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(loadError = true)
            } finally {
                _initialLoadComplete.value = true
            }
        }
    }

    // shared by init (repository load) and addCurrentSessionDrinks (manual refresh) - one emit, not one per drink
    private fun applyLoadedDrinks(drinks: List<Drink>) {
        _uiState.value = enriched(_uiState.value.copy(drinks = drinks))
    }

    private fun withTimeSettings(
        startTimeMin: Int = _uiState.value.timeSettings.startTimeMin,
        endTimeMin: Int = _uiState.value.timeSettings.endTimeMin,
        use24HourTime: Boolean = _uiState.value.timeSettings.use24HourTime
    ) {
        _uiState.value = enriched(
            _uiState.value.copy(timeSettings = TimeSettings(startTimeMin, endTimeMin, use24HourTime))
        )
    }

    /** Recomputes every derived field (BAC, duration, texts) from [state]. */
    private fun enriched(state: HomeUiState): HomeUiState {
        val newBac = calculateBACInternal(state.drinks, state.timeSettings)
        val soberMin = SessionTimeFormatting.estimatedSoberTimeMin(state.timeSettings.endTimeMin, newBac)
        return state.copy(
            bacValue = newBac,
            bacState = determineBacState(newBac),
            standardDrinksConsumed = calcStandardDrinks(state.drinks),
            drinkingDuration = BacCalculator.hoursElapsed(
                state.timeSettings.startTimeMin, state.timeSettings.endTimeMin
            ),
            sessionDurationText = SessionTimeFormatting.formatSessionDuration(
                state.timeSettings.startTimeMin, state.timeSettings.endTimeMin
            ),
            estimatedSoberText = soberMin?.let {
                SessionTimeFormatting.formatClockTime(it, state.timeSettings.use24HourTime)
            },
            isProfileConfigured = profileInit && profileWeight > 0.0
        )
    }

    fun addDrink(drink: Drink) {
        viewModelScope.launch {
            _uiState.value = enriched(_uiState.value.copy(drinks = _uiState.value.drinks + drink))
        }
    }

    fun deleteDrinkAt(position: Int) {
        viewModelScope.launch {
            val current = _uiState.value
            if (position >= current.drinks.size) return@launch
            repository.deleteCurrentSessionAt(position)
            val newDrinks = current.drinks.toMutableList().apply { removeAt(position) }
            _uiState.value = enriched(current.copy(drinks = newDrinks))
        }
    }

    fun editDrinkAt(position: Int): Drink? = _uiState.value.drinks.getOrNull(position)

    fun updateTimeSettings(
        startTimeMin: Int,
        endTimeMin: Int,
        use24HourTime: Boolean = _uiState.value.timeSettings.use24HourTime
    ) {
        viewModelScope.launch {
            settingsRepository.setStartTimeMin(startTimeMin)
            settingsRepository.setEndTimeMin(endTimeMin)
            settingsRepository.setUse24HourTime(use24HourTime)
            withTimeSettings(startTimeMin, endTimeMin, use24HourTime)
        }
    }

    fun updateProfile(sex: Boolean, weight: Double, weightMeasurement: String) {
        viewModelScope.launch {
            profileSex = sex
            profileWeight = weight
            profileWeightMeasurement = weightMeasurement
            _uiState.value = enriched(_uiState.value)
        }
    }

    fun addCurrentSessionDrinks(drinks: List<Drink>) {
        viewModelScope.launch { applyLoadedDrinks(drinks.toList()) }
    }

    fun recalibrate() {
        viewModelScope.launch { _uiState.value = enriched(_uiState.value) }
    }

    fun clearSession() {
        viewModelScope.launch {
            repository.clearCurrentSession()
            _uiState.value = enriched(_uiState.value.copy(drinks = emptyList()))
        }
    }

    fun onAddDrinkClicked(context: Context) {
        val activity = context as? android.app.Activity ?: return
        val intent = Intent(activity, AddDrinkActivity::class.java)
        intent.putExtra("CAN_UNFAVORITE", true)
        intent.putExtra("FAVORITED", false)
        activity.startActivity(intent)
    }

    fun onFavoriteClicked(drink: Drink) {
        val wasFavorited = drink.favorited
        viewModelScope.launch {
            if (!wasFavorited) {
                repository.insertRowInFavoritesTable(drink.name, drink.id)
            } else {
                repository.deleteFavoriteByName(drink.name)
            }
            // only flip once the write succeeds - a failed write must leave the UI matching the DB
            drink.favorited = !wasFavorited
        }
    }

    fun showDisclaimer(context: Context) {
        val activity = context as? android.app.Activity ?: return
        val dialog = SimpleDialog(activity, activity.layoutInflater)
        dialog.setTitle(activity.getString(R.string.disclaimer))
        dialog.setBody(activity.getString(R.string.disclaimer_body))
        dialog.setNeutralFunction { dialog.dismiss() }
    }

    fun calculateBACValue(): Double = calculateBACInternal(
        _uiState.value.drinks, _uiState.value.timeSettings
    )
    fun getStandardDrinksConsumed(): Double = _uiState.value.standardDrinksConsumed
    fun getDrinkingDuration(): Double = _uiState.value.drinkingDuration
    fun getConverter(): Converter = Converter()

    sealed interface LogAction {
        data class UpdateExistingLog(val logDate: Int, val existingBac: Double, val existingDuration: Double) : LogAction
        data object CreateNewLog : LogAction
    }

    fun checkOrCreateLog(logDate: Int): LogAction? {
        if (!_initialLoadComplete.value) return null
        val existingHeader = _existingHeaders.find { it.date == logDate }
        return if (existingHeader != null) {
            LogAction.UpdateExistingLog(logDate, existingHeader.bac, existingHeader.duration)
        } else {
            LogAction.CreateNewLog
        }
    }

    suspend fun logSessionWithDate(logDate: Int): Boolean {
        _initialLoadComplete.first { it }
        val current = _uiState.value
        if (current.drinks.isEmpty()) return false
        
        val result = runCatching {
            val existing = _existingHeaders.find { it.date == logDate }
            if (existing != null) {
                repository.deleteLog(existing.date)
                repository.insertRowInLogTable(logDate, current.bacValue, current.drinkingDuration)
                repository.pushDrinksToLogDrinks(logDate, current.drinks)
                _existingHeaders = _existingHeaders.map { if (it.date == existing.date) com.wit.jasonfagerberg.nightsout.models.LogHeader(logDate, current.bacValue, current.drinkingDuration) else it }.toMutableList()
            } else {
                repository.insertRowInLogTable(logDate, current.bacValue, current.drinkingDuration)
                repository.pushDrinksToLogDrinks(logDate, current.drinks)
                _existingHeaders.add(com.wit.jasonfagerberg.nightsout.models.LogHeader(logDate, current.bacValue, current.drinkingDuration))
            }
        }
        if (result.isSuccess) clearSession()
        else Log.e(TAG, "Failed to log session for $logDate", result.exceptionOrNull())
        return result.isSuccess
    }

    fun getExistingHeaders(): List<com.wit.jasonfagerberg.nightsout.models.LogHeader> = _existingHeaders.toList()

    private var _existingHeaders: MutableList<com.wit.jasonfagerberg.nightsout.models.LogHeader> = ArrayList()

    private fun calcStandardDrinks(drinks: List<Drink>): Double {
        val converter = Converter()
        val bacDrinks = drinks.map {
            BacCalculator.Drink(converter.drinkVolumeToFluidOz(it.amount, it.measurement), it.abv)
        }
        return converter.fluidOzToGrams(BacCalculator.alcoholOz(bacDrinks)) / 14.0
    }

    private fun calculateBACInternal(drinks: List<Drink>, timeSettings: TimeSettings): Double {
        val converter = Converter()
        val bacDrinks = drinks.map {
            BacCalculator.Drink(converter.drinkVolumeToFluidOz(it.amount, it.measurement), it.abv)
        }
        val weightInLbs = converter.weightToLbs(profileWeight, profileWeightMeasurement)
        return BacCalculator.calculate(
            bacDrinks, weightInLbs, profileSex,
            timeSettings.startTimeMin, timeSettings.endTimeMin
        )
    }

    private fun determineBacState(bac: Double): BacState {
        if (!bac.isFinite() || bac < 0.0) return BacState.Sober
        return when {
            bac >= 0.4 -> BacState.Dead
            bac >= 0.2 -> BacState.InDanger
            bac > 0.12 -> BacState.ShitFaced
            bac > 0.07 -> BacState.Drunk
            bac > 0.04 -> BacState.Tipsy
            else -> BacState.Sober
        }
    }
}
