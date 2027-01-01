package com.wit.jasonfagerberg.nightsout.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.sqlite.SQLiteException
import androidx.lifecycle.viewModelScope
import com.wit.jasonfagerberg.nightsout.database.NightsOutRepository
import com.wit.jasonfagerberg.nightsout.models.Drink
import com.wit.jasonfagerberg.nightsout.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

data class ProfileUiState(
    val sex: Boolean? = null,
    val weightText: String = "",
    val weightMeasurement: String = "kg",
    // false until the first successful save; drives the setup banner
    val profileInit: Boolean = false,
    val favorites: List<Drink> = emptyList()
)

class ProfileViewModel(
    private val settingsRepo: SettingsRepository,
    private val repository: NightsOutRepository
) : ViewModel() {

    private companion object {
        const val TAG = "ProfileViewModel"
    }

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    // Mirrors profileInit; stored sex/weight defaults (true / 0f) are only
    // applied once a profile has actually been saved.
    private var configured: Boolean = false

    init {
        viewModelScope.launch {
            // Snapshot first: on a fresh install the stored defaults must not
            // masquerade as a configured profile, so sex stays null and the
            // weight field stays empty until the user saves.
            configured = settingsRepo.profileInit.first()
            _uiState.value = _uiState.value.copy(profileInit = configured)
            if (configured) {
                val weight = settingsRepo.profileWeight.first()
                val measurement = settingsRepo.profileWeightMeasurement.first()
                _uiState.value = _uiState.value.copy(
                    sex = settingsRepo.profileSex.first(),
                    weightText = if (weight > 0f) formatWeight(weight) else "",
                    weightMeasurement = if (measurement in listOf("kg", "lbs")) measurement else "kg"
                )
            }
            settingsRepo.profileInit.collect { init ->
                configured = init
                _uiState.value = _uiState.value.copy(profileInit = init)
            }
        }
        viewModelScope.launch {
            settingsRepo.profileSex.collect {
                if (configured) _uiState.value = _uiState.value.copy(sex = it)
            }
        }
        viewModelScope.launch {
            settingsRepo.profileWeight.collect {
                if (configured && it > 0f) {
                    _uiState.value = _uiState.value.copy(weightText = formatWeight(it))
                }
            }
        }
        viewModelScope.launch {
            settingsRepo.profileWeightMeasurement.collect {
                if (configured && it in listOf("kg", "lbs")) {
                    _uiState.value = _uiState.value.copy(weightMeasurement = it)
                }
            }
        }
        loadFavorites()
    }

    private fun loadFavorites() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(favorites = repository.pullFavoriteDrinks())
            } catch (e: SQLiteException) {
                Log.e(TAG, "Failed to load favorites", e)
            }
        }
    }

    // Re-read favorites when the Profile route is shown again, so changes
    // made in Add Drink (add / clear) are not hidden behind the init load.
    fun refreshFavorites() = loadFavorites()

    private fun formatWeight(weight: Float): String =
        if (weight % 1.0f == 0.0f) weight.toInt().toString() else weight.toString()

    fun setSex(isMale: Boolean) { _uiState.value = _uiState.value.copy(sex = isMale) }
    fun setWeightText(text: String) { _uiState.value = _uiState.value.copy(weightText = text) }
    fun setWeightMeasurement(m: String) { _uiState.value = _uiState.value.copy(weightMeasurement = m) }

    fun removeFavorite(drink: Drink) {
        viewModelScope.launch {
            try {
                repository.deleteFavoriteByName(drink.name)
                _uiState.value = _uiState.value.copy(favorites = _uiState.value.favorites.filter { it.id != drink.id })
            } catch (e: SQLiteException) {
                Log.e(TAG, "Failed to remove favorite", e)
            }
        }
    }

    fun saveProfile(context: android.content.Context) {
        viewModelScope.launch {
            when (val result = doSave()) {
                is SaveResult.Success -> context.showToast("Profile Saved!")
                is SaveResult.Invalid -> context.showToast("Please fill in all fields", true)
                is SaveResult.Error -> {
                    Log.e(TAG, "Failed to save profile", result.error)
                    context.showToast("Couldn't Save Profile", true)
                }
            }
        }
    }

    private sealed interface SaveResult {
        data object Success : SaveResult
        data object Invalid : SaveResult
        data class Error(val error: Throwable) : SaveResult
    }

    private suspend fun doSave(): SaveResult {
        val uis = _uiState.value
        val sex = uis.sex
        val weightStr = uis.weightText
        if (sex == null || weightStr.isEmpty()) return SaveResult.Invalid
        val w = weightStr.toDoubleOrNull() ?: return SaveResult.Invalid
        if (w < 20) return SaveResult.Invalid
        return try {
            settingsRepo.setProfileInit(true)
            settingsRepo.setProfileSex(sex)
            settingsRepo.setProfileWeight(w.toFloat())
            settingsRepo.setProfileWeightMeasurement(uis.weightMeasurement)
            SaveResult.Success
        } catch (e: IOException) { SaveResult.Error(e) }
    }
}
