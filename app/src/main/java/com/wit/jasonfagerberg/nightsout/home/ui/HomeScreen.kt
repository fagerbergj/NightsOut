package com.wit.jasonfagerberg.nightsout.home.ui

import android.app.TimePickerDialog
import android.content.ContextWrapper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.home.BacState
import com.wit.jasonfagerberg.nightsout.home.TimeSettings
import com.wit.jasonfagerberg.nightsout.home.HomeViewModel
import com.wit.jasonfagerberg.nightsout.models.Drink
import com.wit.jasonfagerberg.nightsout.ui.theme.LocalNightsOutColors
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutCard
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutSection
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTopAppBar
import com.wit.jasonfagerberg.nightsout.ui.theme.semanticColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

@Suppress("LongMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isDarkMode: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null,
    onAddDrinkClicked: () -> Unit,
    onDrinksLoadFailed: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val drinks = uiState.drinks
    val bacValue = uiState.bacValue
    val bacState = uiState.bacState
    val timeSettings = uiState.timeSettings

    LaunchedEffect(uiState.loadError) {
        if (uiState.loadError) onDrinksLoadFailed()
    }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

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

    // Roll the subtitle over at midnight even if the composition stays alive.
    var dayKey by remember { mutableStateOf(System.currentTimeMillis() / TimeUnit.DAYS.toMillis(1)) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            delay(TimeUnit.DAYS.toMillis(1) - now % TimeUnit.DAYS.toMillis(1) + TimeUnit.SECONDS.toMillis(1))
            dayKey = System.currentTimeMillis() / TimeUnit.DAYS.toMillis(1)
        }
    }
    val today = remember(dayKey) {
        SimpleDateFormat("EEEE, MMMM d", Locale.US).format(Date())
    }
    Scaffold(
        topBar = {
            NightsOutTopAppBar(
                title = stringResource(R.string.tonight),
                subtitle = today,
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme
            )
        }
    ) { paddingValues ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = onAddDrinkClicked,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp)
        ) {
            Text(stringResource(R.string.add_drink), fontSize = 18.sp)
        }

        NightsOutSection(
            title = stringResource(R.string.drinking_window),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.start_drinking),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
                OutlinedTextField(
                    value = formatTime(timeSettings.startTimeMin, timeSettings.use24HourTime),
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(0.5f),
                    enabled = false,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.end_drinking),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
                OutlinedTextField(
                    value = formatTime(timeSettings.endTimeMin, timeSettings.use24HourTime),
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(0.5f),
                    enabled = false,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center)
                )
            }
        }
        }

        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))

        if (drinks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_drinks_yet),
                    style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(drinks, key = { _, drink -> drink.id }) { index, drink ->
                    DrinkListItem(
                        drink = drink,
                        onDelete = { viewModel.deleteDrinkAt(index) },
                        onFavoriteToggle = { viewModel.onFavoriteClicked(it) }
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))

        BacReadout(bacState = bacState, bacValue = bacValue)

        Spacer(modifier = Modifier.height(8.dp))
    }
    }
}

@Composable
fun DrinkListItem(
    drink: Drink,
    onDelete: () -> Unit,
    onFavoriteToggle: (Drink) -> Unit
) {
    // swipe start-to-end is the only delete path; a tap is reserved for a future edit action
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
        NightsOutCard(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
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

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = drink.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        val favIconRes = if (drink.favorited) {
                            R.drawable.favorite_red_18dp
                        } else {
                            R.drawable.favorite_border_red_18dp
                        }
                        Image(
                            painter = painterResource(favIconRes),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).clickable { onFavoriteToggle(drink) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.SpaceEvenly) {
                        Text(
                            text = "ABV: ${"%.1f".format(drink.abv)}%",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${"%.1f".format(drink.amount)} ${drink.measurement}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialogWrapper(
    context: android.content.Context,
    initialHour: Int,
    initialMinute: Int,
    use24HourTime: Boolean,
    onTimeSet: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val currentOnTimeSet by rememberUpdatedState(onTimeSet)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(context, initialHour, initialMinute, use24HourTime) {
        val activity = findActivity(context)
        if (activity == null) {
            currentOnDismiss()
            onDispose {}
        } else {
            val converter = com.wit.jasonfagerberg.nightsout.utils.Converter()
            val themeRes = converter.appThemeToDialogTheme[
                R.style.AppTheme
            ]
            val dialog = TimePickerDialog(
                android.view.ContextThemeWrapper(context, themeRes),
                TimePickerDialog.OnTimeSetListener { _, hour, minute ->
                    currentOnTimeSet(hour, minute)
                },
                initialHour, initialMinute, use24HourTime
            ).apply {
                setButton(TimePickerDialog.BUTTON_NEUTRAL, "Now") { _, _ ->
                    val now = Calendar.getInstance()
                    currentOnTimeSet(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
                    dismiss()
                }
                setOnDismissListener { currentOnDismiss() }
                show()
            }
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
}

@Composable
fun BacReadout(
    bacState: BacState,
    bacValue: Double
) {
    val formattedBac = "%.3f".format(bacValue)
    val statusText = when (bacState) {
        BacState.Dead -> "Dead"
        BacState.InDanger -> "In Danger"
        BacState.ShitFaced -> "Shit Faced"
        BacState.Drunk -> "Drunk"
        BacState.Tipsy -> "Tipsy"
        BacState.Sober -> "Sober"
    }

    val bacColor = bacState.semanticColor(LocalNightsOutColors.current)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formattedBac,
                fontSize = 60.sp,
                fontWeight = FontWeight.Bold,
                color = bacColor
            )
        }
        Text(
            text = statusText,
            fontSize = 18.sp,
            color = bacColor,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

private fun findActivity(context: android.content.Context): android.app.Activity? {
    var ctx = context
    while (ctx is ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun convertToMinutes(timeMin: Int): Int = if (timeMin == -1) 0 else timeMin % 60
private fun convertToHours(timeMin: Int): Int = if (timeMin == -1) 0 else timeMin / 60

private fun formatTime(timeMin: Int, use24HourTime: Boolean): String {
    if (timeMin == -1) return ""
    val converter = com.wit.jasonfagerberg.nightsout.utils.Converter()
    return converter.timeToString(timeMin, use24HourTime)
}
