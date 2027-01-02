package com.wit.jasonfagerberg.nightsout.log.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.log.LogDateKeys
import com.wit.jasonfagerberg.nightsout.models.LogHeader
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutCard
import java.util.Calendar
import java.util.Locale

private val WEEKDAY_LABELS = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")

private const val DAYS_PER_WEEK = 7

@Composable
@Suppress("LongMethod", "LongParameterList")
fun LogCalendarScreen(
    uiState: LogUiState,
    todayDate: Int,
    onDaySelected: (Int) -> Unit,
    onMoveDay: (Int) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onRetryLoadDrinks: () -> Unit
) {
    val header = uiState.selectedHeader
    // Single outer LazyColumn so the drink list stays reachable on compact
    // screens (where a fixed calendar + stats header would otherwise squeeze a
    // nested list to zero height).
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
    ) {
        item(key = "calendar") {
            MonthlyCalendar(
                viewYear = uiState.viewYear,
                viewMonthZeroBased = uiState.viewMonthZeroBased,
                selectedDate = uiState.selectedDate,
                todayDate = todayDate,
                loggedDates = uiState.loggedDates,
                onDaySelected = onDaySelected,
                onShiftMonth = onShiftMonth
            )
        }

        item(key = "day_nav") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onMoveDay(-1) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.log_previous_day)
                    )
                }
                Text(
                    text = LogDateKeys.selectedDayLabel(uiState.selectedDate),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onMoveDay(1) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.log_next_day)
                    )
                }
            }
        }

        item(key = "stats") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    value = uiState.drinks.size.toString(),
                    label = stringResource(R.string.log_stat_drinks),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    value = String.format(Locale.US, "%.3f", header?.bac ?: 0.0),
                    label = stringResource(R.string.log_stat_peak_bac),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    value = header?.durationString ?: "0:00",
                    label = stringResource(R.string.log_stat_duration),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when {
            uiState.isLoading -> item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.drinksLoadError -> item(key = "error") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.log_drinks_load_failed),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = onRetryLoadDrinks) {
                        Text(text = stringResource(R.string.retry))
                    }
                }
            }

            uiState.drinks.isEmpty() -> item(key = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(
                            R.string.no_drinks_logged_on,
                            LogHeader(uiState.selectedDate).dateString
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> itemsIndexed(
                items = uiState.drinks,
                key = { index, drink -> "${drink.id}_$index" }
            ) { index, drink ->
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    DrinkCard(drink)
                    if (index != uiState.drinks.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}

@Composable
@Suppress("LongMethod", "LongParameterList")
private fun MonthlyCalendar(
    viewYear: Int,
    viewMonthZeroBased: Int,
    selectedDate: Int,
    todayDate: Int,
    loggedDates: Set<Int>,
    onDaySelected: (Int) -> Unit,
    onShiftMonth: (Int) -> Unit
) {
    val firstOfMonth = LogDateKeys.fromParts(viewYear, viewMonthZeroBased, 1)
    val leadingBlanks = LogDateKeys.toCalendar(firstOfMonth).get(Calendar.DAY_OF_WEEK) - 1
    val days = LogDateKeys.daysInMonth(viewYear, viewMonthZeroBased)
    val cells = (0 until leadingBlanks + days).map { offset ->
        LogDateKeys.addDays(firstOfMonth, offset - leadingBlanks)
    }
    val monthTitle = LogHeader(firstOfMonth).monthName

    NightsOutCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onShiftMonth(-1) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.log_previous_month)
                    )
                }
                Text(
                    text = "$monthTitle $viewYear",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onShiftMonth(1) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.log_next_month)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_LABELS.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            cells.chunked(DAYS_PER_WEEK).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        CalendarDayCell(
                            date = date,
                            inDisplayedMonth = LogDateKeys.parse(date).monthZeroBased == viewMonthZeroBased &&
                                LogDateKeys.parse(date).year == viewYear,
                            isSelected = date == selectedDate,
                            isToday = date == todayDate,
                            hasLoggedDrinks = date in loggedDates,
                            onClick = { onDaySelected(date) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Pad a short final row so the grid keeps seven columns.
                    repeat(DAYS_PER_WEEK - week.size) {
                        Box(modifier = Modifier.weight(1f).height(44.dp))
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("LongParameterList")
private fun CalendarDayCell(
    date: Int,
    inDisplayedMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    hasLoggedDrinks: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val header = LogHeader(date)
    val cellModifier = modifier
        .height(44.dp)
        .semantics { contentDescription = "${header.dateString}, ${header.year}" }
        .clickable(onClick = onClick)
        .padding(2.dp)
    Box(
        modifier = cellModifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .then(
                    if (isSelected) {
                        Modifier.background(MaterialTheme.colorScheme.primary)
                    } else if (isToday) {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = header.day.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        inDisplayedMonth -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    }
                )
                if (hasLoggedDrinks) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.primary,
                                CircleShape
                            )
                    )
                } else {
                    Spacer(Modifier.height(5.dp))
                }
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    NightsOutCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

