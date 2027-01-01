package com.wit.jasonfagerberg.nightsout.log.ui

import android.database.SQLException
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.database.NightsOutRepository
import com.wit.jasonfagerberg.nightsout.models.Drink
import com.wit.jasonfagerberg.nightsout.models.LogHeader
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTopAppBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object KoinRepo : KoinComponent {
    val repository: NightsOutRepository get() = get()
}

private const val TAG = "LogNavScreen"

private suspend fun loadLogHeaders(): List<LogHeader>? =
    withContext(Dispatchers.IO) {
        try {
            KoinRepo.repository.pullLogHeaders().toList()
        } catch (e: SQLException) {
            Log.e(TAG, "Failed to load log headers", e)
            null
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Failed to load log headers", e)
            null
        }
    }

/** NavHost entry-point for the Log screen. Populates calendar headers and log items from repo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogNavScreen(
    isDarkMode: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null
) {
    var headers by remember { mutableStateOf<List<LogHeader>>(emptyList()) }
    var headerLoadError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val loaded = loadLogHeaders()
        if (loaded != null) {
            headers = loaded
        } else {
            headerLoadError = true
        }
    }

    var selectedDate by remember { mutableIntStateOf(currentDateToInt()) }
    
    // Log items built from headers + drinks, refreshed when date or headers change
    val logItems = remember(selectedDate, headers) { mutableStateListOf<LogItem>() }
    var isLoading by remember(selectedDate) { mutableStateOf(false) }

    LaunchedEffect(selectedDate) {
        if (headers.isEmpty()) return@LaunchedEffect
        isLoading = true
        withContext(Dispatchers.IO) {
            logItems.clear()
            val idx = headers.indexOfFirst { it.date == selectedDate }
            if (idx >= 0) {
                logItems.add(LogItem.Header(headers[idx]))
                val drinks = KoinRepo.repository.getLoggedDrinks(selectedDate)
                drinks.forEach { logItems.add(LogItem.Drink(it)) }
            } else {
                logItems.add(LogItem.Header(LogHeader(selectedDate)))
            }
        }
        isLoading = false
    }

    val selectedHeader = headers.find { it.date == selectedDate } ?: LogHeader(selectedDate)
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
        if (headerLoadError) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(text = stringResource(R.string.log_load_failed))
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                LogCalendarScreen(
                    logList = logItems.toList(),
                    selectedDate = selectedDate,
                    onMoveDayRequested = { newDate -> selectedDate = newDate }
                )
            }
        }
    }
}

fun currentDateToInt(): Int = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()).toInt()
