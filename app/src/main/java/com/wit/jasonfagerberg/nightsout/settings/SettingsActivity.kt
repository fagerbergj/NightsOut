package com.wit.jasonfagerberg.nightsout.settings

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.addDrink.AddDrinkActivity
import com.wit.jasonfagerberg.nightsout.constants.Constants
import com.wit.jasonfagerberg.nightsout.main.MainActivity
import com.wit.jasonfagerberg.nightsout.main.NightsOutActivity
import com.wit.jasonfagerberg.nightsout.notification.BacNotificationService
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class SettingsActivity : NightsOutActivity() {

    private val repository: SettingsRepository by inject()
    private val viewModel: SettingsViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(ComposeView(this).apply {
            setContent {
                val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
                val darkMode = isDarkForMode(themeMode, isSystemInDarkTheme())
                val showBac by viewModel.showBacNotification.collectAsStateWithLifecycle()
                val use24h by viewModel.use24HourTime.collectAsStateWithLifecycle()
                NightsOutTheme(darkMode = darkMode) {
                    SettingsScreen(
                        showBac = showBac,
                        isDarkMode = darkMode,
                        use24h = use24h,
                        onBack = { this@SettingsActivity.onBackPressedDispatcher.onBackPressed() },
                        onToggleBac = { enabled ->
                            lifecycleScope.launch {
                                repository.setShowBacNotification(enabled)
                                val isInit = repository.profileInit.first()
                                if (enabled && isInit) {
                                    requestNotificationPermissionIfNeeded()
                                    val startIntent = Intent(this@SettingsActivity, BacNotificationService::class.java).apply {
                                        action = Constants.ACTION.START_SERVICE
                                    }
                                    startService(startIntent)
                                } else if (!enabled) {
                                    val stopIntent = Intent(application, BacNotificationService::class.java).apply {
                                        action = Constants.ACTION.UPDATE_NOTIFICATION
                                    }
                                    stopService(stopIntent)
                                }
                            }
                        },
                        onToggleDarkMode = viewModel::toggleDarkTheme,
                        onToggle24h = { enabled ->
                            lifecycleScope.launch {
                                repository.setUse24HourTime(enabled)
                                val intent = Intent(application, BacNotificationService::class.java).apply {
                                    action = Constants.ACTION.UPDATE_NOTIFICATION
                                }
                                startService(intent)
                            }
                        }
                    )
                }
            }
        })
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val intent = if (mBackStack.peek() == 4) {
                    mBackStack.pop()
                    Intent(this@SettingsActivity, AddDrinkActivity::class.java)
                } else {
                    Intent(this@SettingsActivity, MainActivity::class.java)
                }
                startActivity(intent)
            }
        })
    }
}
