package com.wit.jasonfagerberg.nightsout.addDrink.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.addDrink.AddDrinkViewModel
import com.wit.jasonfagerberg.nightsout.addDrink.AlcoholSource
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutCard
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTopAppBar

@Suppress("LongMethod", "CyclomaticComplexMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDrinkScreen(
    viewModel: AddDrinkViewModel,
    isDarkMode: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val ingredientsList by viewModel.complexIngredients.collectAsState()
    var complexChecked by remember { mutableStateOf(uiState.complexMode) }
    var showConfirmDialog by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val measurements = LocalContext.current.resources
        .getStringArray(R.array.volume_measurements)?.toList() ?: emptyList()

    Scaffold(
        topBar = {
            NightsOutTopAppBar(
                title = stringResource(R.string.add_drink),
                navigationIcon = {
                    IconButton(onClick = {
                        // clear focus/keyboard first so Back works on the first tap
                        focusManager.clearFocus(force = true)
                        viewModel.navigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleFavorite) {
                        Icon(
                            imageVector = if (uiState.favorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(R.string.favorite_drink),
                            tint = if (uiState.favorited) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme
            )
        },
        // sticky footer: only the primary CTA, so the scrollable form never clips behind it
        bottomBar = {
            Button(
                onClick = { viewModel.submitDrinkAsync() },
                enabled = !uiState.submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.favorited) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                    contentColor = if (uiState.favorited) MaterialTheme.colorScheme.onError
                        else MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    if (uiState.favorited) stringResource(R.string.add_and_favorite)
                    else stringResource(R.string.add),
                    fontSize = 18.sp
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.favorites.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.favorites_quick_fill),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.favorites.forEach { drink ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.onDrinkSelected(drink) },
                                label = { Text(drink.name) }
                            )
                        }
                    }
                }
            }

            if (uiState.recents.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.recents_quick_fill),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.recents.forEach { drink ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.onDrinkSelected(drink) },
                                label = { Text(drink.name) }
                            )
                        }
                    }
                }
            }

            // Drink name autocomplete
            item {
                var showSuggestions by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = showSuggestions && uiState.searchResults.isNotEmpty(),
                    onExpandedChange = { showSuggestions = it && uiState.searchResults.isNotEmpty() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = { text ->
                            viewModel.onNameChanged(text)
                            viewModel.onSearchChanged(text)
                        },
                        label = { Text(stringResource(R.string.name)) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                        supportingText = if ("name" in uiState.inputErrors) { { Text("Invalid input") } } else null,
                        isError = "name" in uiState.inputErrors,
                        singleLine = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showSuggestions) }
                    )
                    if (showSuggestions && uiState.searchResults.isNotEmpty()) {
                        ExposedDropdownMenu(
                            expanded = showSuggestions,
                            onDismissRequest = { showSuggestions = false }
                        ) {
                            uiState.searchResults.forEach { drink ->
                                DropdownMenuItem(
                                    onClick = { viewModel.onDrinkSelected(drink); showSuggestions = false },
                                    text = {
                                        Column {
                                            Text(drink.name)
                                            if (drink.abv > 0 || drink.amount > 0) {
                                                Text("${"%.1f".format(drink.abv)}% · ${drink.amount} ${drink.measurement}")
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // ABV input
            item {
                OutlinedTextField(
                    value = uiState.abvText,
                    onValueChange = viewModel::onAbvChanged,
                    label = { Text(stringResource(R.string.abv)) },
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = if ("abv" in uiState.inputErrors) { { Text("Invalid input") } } else null,
                    isError = "abv" in uiState.inputErrors,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    trailingIcon = { Text("%", modifier = Modifier.padding(end = 8.dp)) }
                )
            }

            // Amount input + visible unit badge
            item {
                Text(stringResource(R.string.amount), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.amountText,
                        onValueChange = viewModel::onAmountChanged,
                        modifier = Modifier.weight(1f),
                        supportingText = if ("amount" in uiState.inputErrors) { { Text("Invalid input") } } else null,
                        isError = "amount" in uiState.inputErrors,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = unitDisplayLabel(uiState.measurement),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Visible unit selector — the selected unit is always on screen
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    measurements.forEach { meas ->
                        FilterChip(
                            selected = meas == uiState.measurement,
                            onClick = { viewModel.onMeasurementChanged(meas) },
                            label = { Text(unitDisplayLabel(meas)) }
                        )
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = complexChecked, onCheckedChange = {
                        complexChecked = it
                        viewModel.onComplexModeChanged(it)
                    })
                    Text(stringResource(R.string.multiple_alcohol_sources), Modifier.padding(start = 8.dp), fontSize = 18.sp)
                }
            }

            // Complex mode: alcohol source list
            if (complexChecked && ingredientsList.isNotEmpty()) {
                itemsIndexed(ingredientsList) { index, source ->
                    AlcoholSourceCard(source, viewModel, index)
                }
            }

            // Add alcohol source button when in complex mode
            if (complexChecked) {
                item {
                    Button(
                        onClick = { viewModel.addAlcoholSource() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.abvText.isNotBlank() && uiState.amountText.isNotBlank()
                    ) { Text(stringResource(R.string.add_alcohol_source)) }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showConfirmDialog = "clear_favorites" }) {
                        Text(stringResource(R.string.clear_favorites_list))
                    }
                    TextButton(onClick = { showConfirmDialog = "clear_recents" }) {
                        Text(stringResource(R.string.clear_recents_list))
                    }
                }
            }

            // Spacer so content doesn't hide behind bottomBar
            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    // Confirm dialog
    showConfirmDialog?.let { action ->
        AlertDialog(
            onDismissRequest = { showConfirmDialog = null },
            title = { Text(if (action == "clear_favorites") "Clear Favorites?" else "Clear Recents?") },
            text = { Text(if (action == "clear_favorites") "Are you sure?" else "Are you sure?") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = null
                    if (action == "clear_favorites") viewModel.clearFavoritesAndDB {}
                    else viewModel.clearRecentsAndDB {}
                }) { Text("Yes") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = null }) { Text("No") }
            }
        )
    }
}

private fun unitDisplayLabel(measurement: String): String =
    if (measurement == "wine glasses") "wine" else measurement

@Composable
private fun AlcoholSourceCard(
    source: AlcoholSource,
    viewModel: AddDrinkViewModel,
    index: Int
) {
    var showConfirm by remember { mutableStateOf(false) }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Remove Alcohol Source?") },
            confirmButton = {
                TextButton(onClick = { viewModel.removeAlcoholSourceAt(index); showConfirm = false }) { Text("Yes") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("No") }
            }
        )
    }

    NightsOutCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        onClick = { showConfirm = true }
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Text("#${index + 1}", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Text(
                String.format(LocalLocale.current.platformLocale, "%.2f%%", source.abv),
                modifier = Modifier.weight(1f)
            )
            Text(source.amount.toString(), modifier = Modifier.weight(1f))
            Text(source.measurement, modifier = Modifier.weight(1f))
        }
    }
}

