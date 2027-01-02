package com.wit.jasonfagerberg.nightsout.log.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.log.LogDateKeys
import com.wit.jasonfagerberg.nightsout.models.LogHeader
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTopAppBar

/** NavHost entry-point for the Log screen. All state lives in [LogViewModel]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogNavScreen(
    viewModel: LogViewModel,
    isDarkMode: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    // Re-read logs on every Log entry so a session logged on Home shows up
    // immediately instead of the activity-scoped ViewModel's init-time load.
    LaunchedEffect(Unit) { viewModel.refreshLogs() }
    val todayDate = remember { LogDateKeys.todayKey() }
    val selectedHeader = uiState.selectedHeader ?: LogHeader(uiState.selectedDate)

    Scaffold(
        topBar = {
            NightsOutTopAppBar(
                title = stringResource(R.string.drink_log),
                subtitle = "${selectedHeader.monthName} ${selectedHeader.day}, ${selectedHeader.year}",
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme
            )
        }
    ) { paddingValues ->
        if (uiState.loadError) {
            Column(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = stringResource(R.string.log_load_failed))
                TextButton(onClick = viewModel::retryLoad) {
                    Text(text = stringResource(R.string.retry))
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                LogCalendarScreen(
                    uiState = uiState,
                    todayDate = todayDate,
                    onDaySelected = viewModel::selectDate,
                    onMoveDay = viewModel::moveDay,
                    onShiftMonth = viewModel::shiftViewMonth,
                    onRetryLoadDrinks = viewModel::retryLoadDrinks
                )
            }
        }
    }
}
