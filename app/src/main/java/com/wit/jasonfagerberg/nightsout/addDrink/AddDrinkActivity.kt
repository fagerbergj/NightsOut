package com.wit.jasonfagerberg.nightsout.addDrink

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.addDrink.ui.AddDrinkScreen
import com.wit.jasonfagerberg.nightsout.constants.Constants
import com.wit.jasonfagerberg.nightsout.main.MainActivity
import com.wit.jasonfagerberg.nightsout.settings.SettingsRepository
import com.wit.jasonfagerberg.nightsout.settings.activeThemeIsDark
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.core.context.GlobalContext.get

class AddDrinkActivity : ComponentActivity() {

    private val viewModel: AddDrinkViewModel by lazy { get().get() }
    private val settingsRepo: SettingsRepository by inject()
    private var canUnfavorite = true
    private var isFavorited = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        canUnfavorite = intent.getBooleanExtra("CAN_UNFAVORITE", true)
        isFavorited = intent.getBooleanExtra("FAVORITED", false)

        viewModel.canUnfavorite = canUnfavorite

        viewModel.onDrinkAdded = {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("drinkAdded", true)
            intent.putExtra(Constants.FRAGMENT_ID, if (canUnfavorite) 0 else 2)
            startActivity(intent)
        }
        viewModel.onErrorToast = { msg -> showToast(msg, false) }
        viewModel.onNavigateBack = {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra(Constants.FRAGMENT_ID, if (canUnfavorite) 0 else 2)
            startActivity(intent)
        }

        if (isFavorited) {
            viewModel.setFavorited(true)
        }
        viewModel.setVolumeMeasurementLocale()

        setContent {
            val activeTheme by settingsRepo.activeTheme.collectAsStateWithLifecycle(R.style.AppTheme)
            val darkMode = activeThemeIsDark(activeTheme)
            NightsOutTheme(darkMode = darkMode) {
                AddDrinkScreen(
                    viewModel = viewModel,
                    isDarkMode = darkMode,
                    onToggleTheme = { enabled ->
                        lifecycleScope.launch {
                            settingsRepo.setActiveTheme(
                                if (enabled) R.style.DarkAppTheme else R.style.AppTheme
                            )
                        }
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.loadInitialData()
    }

    private fun showToast(message: String, isLongToast: Boolean) {
        Toast.makeText(this, message, if (isLongToast) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    }
}
