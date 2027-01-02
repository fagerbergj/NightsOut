package com.wit.jasonfagerberg.nightsout.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.home.BacState
import com.wit.jasonfagerberg.nightsout.home.HomeViewModel
import com.wit.jasonfagerberg.nightsout.home.SessionTimeFormatting
import com.wit.jasonfagerberg.nightsout.log.LogDateKeys
import com.wit.jasonfagerberg.nightsout.models.Drink
import com.wit.jasonfagerberg.nightsout.ui.theme.LocalNightsOutColors
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutCard
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTopAppBar
import com.wit.jasonfagerberg.nightsout.ui.theme.semanticColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * LazyColumn key for tonight's drinks: the session position, not the drink id.
 * Identical drinks resolve to one drink id, so keying by id would collide
 * whenever the same drink is added twice.
 */
internal fun homeDrinkListKey(index: Int): Int = index

@Suppress("CyclomaticComplexMethod", "LongMethod", "LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isDarkMode: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null,
    onAddDrinkClicked: () -> Unit,
    onEditDrink: (Int, Drink) -> Unit = { _, _ -> },
    onNavigateToProfile: () -> Unit = {},
    onDrinksLoadFailed: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val drinks = uiState.drinks
    val timeSettings = uiState.timeSettings

    LaunchedEffect(uiState.loadError) {
        if (uiState.loadError) onDrinksLoadFailed()
    }
    // re-read tonight's session on every Home entry (tab switch, return from Add Drink)
    LaunchedEffect(Unit) { viewModel.refreshCurrentSession() }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showBacInfo by remember { mutableStateOf(false) }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var pendingLogDate by remember { mutableStateOf<Int?>(null) }
    var isLogging by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val logSessionSavedText = stringResource(R.string.log_session_saved)
    val logSessionFailedText = stringResource(R.string.log_session_failed)

    // Writes tonight's session for [logDate] and reports the result. The
    // success path clears the session inside logSessionWithDate. The guard
    // is set synchronously, before launching, so a rapid second tap cannot
    // start a second write for the same date (a duplicate insert would hit
    // the log.date primary key and report failure for a saved session).
    fun performLog(logDate: Int) {
        if (isLogging) return
        isLogging = true
        scope.launch {
            val success = try {
                viewModel.logSessionWithDate(logDate)
            } finally {
                isLogging = false
            }
            // Long, not the 4-second default: the confirmation should stay
            // visible long enough to actually be seen (and observed).
            snackbarHostState.showSnackbar(
                message = if (success) logSessionSavedText else logSessionFailedText,
                duration = SnackbarDuration.Long
            )
        }
    }

    val onLogSessionClicked: () -> Unit = {
        // performLog's own early return guards against re-entry while a
        // write is in flight; the button is also disabled then.
        if (drinks.isNotEmpty()) {
            val logDate = LogDateKeys.todayKey()
            when (val action = viewModel.checkOrCreateLog(logDate)) {
                is HomeViewModel.LogAction.CreateNewLog -> performLog(logDate)
                is HomeViewModel.LogAction.UpdateExistingLog -> {
                    pendingLogDate = action.logDate
                    showUpdateConfirm = true
                }
                null -> scope.launch {
                    snackbarHostState.showSnackbar(
                        message = logSessionFailedText,
                        duration = SnackbarDuration.Long
                    )
                }
            }
        }
    }

    if (showStartPicker) {
        TimePickerDialogWrapper(
            context = LocalContext.current,
            initialHour = convertToHours(timeSettings.startTimeMin),
            initialMinute = convertToMinutes(timeSettings.startTimeMin),
            use24HourTime = timeSettings.use24HourTime,
            onTimeSet = { hour, minute ->
                val startMin = hour * 60 + minute
                // first time set: seed the end time too, so BAC has a non-degenerate window
                val endMin = if (timeSettings.endTimeMin == -1) startMin else timeSettings.endTimeMin
                viewModel.updateTimeSettings(startTimeMin = startMin, endTimeMin = endMin)
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        TimePickerDialogWrapper(
            context = LocalContext.current,
            initialHour = convertToHours(timeSettings.endTimeMin),
            initialMinute = convertToMinutes(timeSettings.endTimeMin),
            use24HourTime = timeSettings.use24HourTime,
            onTimeSet = { hour, minute ->
                viewModel.updateTimeSettings(
                    startTimeMin = timeSettings.startTimeMin,
                    endTimeMin = hour * 60 + minute
                )
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false }
        )
    }

    val today = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.US).format(Date())
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            NightsOutTopAppBar(
                title = stringResource(R.string.tonight),
                subtitle = today,
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme
            )
        },
        floatingActionButton = {
            val addDrinkLabel = stringResource(R.string.add_drink)
            ExtendedFloatingActionButton(
                onClick = onAddDrinkClicked,
                modifier = Modifier.semantics { contentDescription = addDrinkLabel },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(addDrinkLabel) }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            // extra bottom padding keeps the last drink's Edit/Delete icons clear of the Add Drink FAB
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BacHeroCard(
                    bacState = uiState.bacState,
                    bacValue = uiState.bacValue,
                    estimatedSoberText = uiState.estimatedSoberText,
                    onInfoClicked = { showBacInfo = true }
                )
            }

            if (!uiState.isProfileConfigured) {
                item {
                    NightsOutCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.profile_setup_prompt),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onNavigateToProfile) {
                                Text(stringResource(R.string.set_up))
                            }
                        }
                    }
                }
            }

            item {
                NightsOutCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.session_time),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SessionTimeChip(
                                label = stringResource(R.string.start_drinking),
                                timeMin = timeSettings.startTimeMin,
                                use24HourTime = timeSettings.use24HourTime,
                                modifier = Modifier.weight(1f),
                                onClick = { showStartPicker = true }
                            )
                            SessionTimeChip(
                                label = stringResource(R.string.end_drinking),
                                timeMin = timeSettings.endTimeMin,
                                use24HourTime = timeSettings.use24HourTime,
                                modifier = Modifier.weight(1f),
                                onClick = { showEndPicker = true }
                            )
                        }
                        val sessionDurationText = uiState.sessionDurationText
                        if (sessionDurationText != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = sessionDurationText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.tonight_drinks),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (drinks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_drinks_yet),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            } else {
                itemsIndexed(drinks, key = { index, _ -> homeDrinkListKey(index) }) { index, drink ->
                    DrinkListItem(
                        drink = drink,
                        onDelete = { viewModel.deleteDrinkAt(index) },
                        onFavoriteToggle = { viewModel.onFavoriteClicked(it) },
                        onEdit = { onEditDrink(index, drink) }
                    )
                }
            }

            // Hidden (not disabled) when Tonight is empty so the empty layout
            // stays uncluttered; as a list item it scrolls clear of the FAB.
            if (drinks.isNotEmpty()) {
                item {
                    Button(
                        onClick = onLogSessionClicked,
                        enabled = !isLogging,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.log_session))
                    }
                }
            }
        }
    }

    if (showBacInfo) {
        BacInfoDialog(
            bacValue = uiState.bacValue,
            drinkingDuration = uiState.drinkingDuration,
            standardDrinksConsumed = uiState.standardDrinksConsumed,
            onDismiss = { showBacInfo = false }
        )
    }

    if (showUpdateConfirm) {
        UpdateLogConfirmDialog(
            onConfirm = {
                showUpdateConfirm = false
                pendingLogDate?.let { performLog(it) }
            },
            onDismiss = { showUpdateConfirm = false }
        )
    }
}

@Composable
private fun UpdateLogConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_log)) },
        text = { Text(stringResource(R.string.update_log_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.update))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun BacHeroCard(
    bacState: BacState,
    bacValue: Double,
    estimatedSoberText: String?,
    onInfoClicked: () -> Unit
) {
    // A non-finite or negative BAC (unconfigured profile) always reads 0.000%.
    val safeBac = if (bacValue.isFinite() && bacValue >= 0.0) bacValue else 0.0
    val bacColor = bacState.semanticColor(LocalNightsOutColors.current)
    NightsOutCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "%.3f%%".format(Locale.US, safeBac),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = bacColor,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = bacColor
                ) {
                    Text(
                        text = bacState.statusText(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onInfoClicked) {
                    Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.bac_info))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = (safeBac / 0.08).coerceIn(0.0, 1.0).toFloat(),
                modifier = Modifier.fillMaxWidth(),
                color = bacColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.bac_progress_to_limit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (estimatedSoberText != null) {
                Text(
                    text = stringResource(R.string.estimated_sober, estimatedSoberText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun BacState.statusText(): String = when (this) {
    BacState.Dead -> "Dead"
    BacState.InDanger -> "In Danger"
    BacState.ShitFaced -> "Shit Faced"
    BacState.Drunk -> "Drunk"
    BacState.Tipsy -> "Tipsy"
    BacState.Sober -> "Sober"
}

@Composable
private fun SessionTimeChip(
    label: String,
    timeMin: Int,
    use24HourTime: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = if (timeMin == -1) stringResource(R.string.set_time)
                else SessionTimeFormatting.formatClockTime(timeMin, use24HourTime),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun DrinkListItem(
    drink: Drink,
    onDelete: () -> Unit,
    onFavoriteToggle: (Drink) -> Unit,
    onEdit: () -> Unit = {}
) {
    // swipe start-to-end is a delete path; explicit edit/delete buttons mirror it
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) onDelete()
            true
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Delete",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        },
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = false
    ) {
        NightsOutCard(modifier = Modifier.fillMaxWidth()) {
            DrinkCardContent(
                drink = drink,
                onDelete = onDelete,
                onFavoriteToggle = onFavoriteToggle,
                onEdit = onEdit
            )
        }
    }
}

@Composable
private fun DrinkCardContent(
    drink: Drink,
    onDelete: () -> Unit,
    onFavoriteToggle: (Drink) -> Unit,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val imageRes = when {
            drink.abv > 20 -> R.drawable.cocktail
            drink.abv > 9.5 -> R.drawable.wine
            else -> R.drawable.beer
        }
        Image(
            painter = painterResource(imageRes),
            contentDescription = null,
            modifier = Modifier.size(62.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        DrinkMeta(
            drink = drink,
            onFavoriteToggle = onFavoriteToggle,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Filled.Edit,
                contentDescription = stringResource(R.string.edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = stringResource(R.string.delete_drink),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DrinkMeta(
    drink: Drink,
    onFavoriteToggle: (Drink) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = drink.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                softWrap = false
            )
            IconButton(
                onClick = { onFavoriteToggle(drink) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (drink.favorited) Icons.Filled.Favorite
                    else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(R.string.favorite_drink),
                    tint = if (drink.favorited) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(horizontalArrangement = Arrangement.SpaceEvenly) {
            Text(
                text = "ABV: ${"%.1f".format(Locale.US, drink.abv)}%",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Text(
                text = "${"%.1f".format(Locale.US, drink.amount)} ${drink.measurement}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
        }
    }
}
