package com.wit.jasonfagerberg.nightsout.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.models.Drink
import com.wit.jasonfagerberg.nightsout.settings.ThemeMode
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutCard
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutSection
import com.wit.jasonfagerberg.nightsout.ui.theme.NightsOutTopAppBar
import androidx.compose.foundation.text.KeyboardOptions

fun android.content.Context.showToast(message: String, isLong: Boolean = false) {
    val duration = if (isLong) android.widget.Toast.LENGTH_LONG else android.widget.Toast.LENGTH_SHORT
    val toast = android.widget.Toast.makeText(this, message, duration)
    toast.setGravity(android.view.Gravity.CENTER, 0, 450)
    toast.show()
}

@Suppress("LongMethod", "LongParameterList")
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    isDarkMode: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onAppearanceChange: (ThemeMode) -> Unit = {},
    showBacNotification: Boolean = true,
    onToggleBacNotification: (Boolean) -> Unit = {},
    onManageFavoritesRecents: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val ctx = LocalContext.current
    var drinkToRemove by remember { mutableStateOf<Drink?>(null) }

    Scaffold(
        topBar = {
            NightsOutTopAppBar(
                title = stringResource(R.string.fragment_profile_name),
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (!uiState.profileInit) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.profile_setup_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.profile_setup_body),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            NightsOutSection(title = stringResource(R.string.weight)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.weightText,
                        onValueChange = viewModel::setWeightText,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = uiState.weightMeasurement == "lbs",
                            onClick = { viewModel.setWeightMeasurement("lbs") },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text(stringResource(R.string.weight_lb))
                        }
                        SegmentedButton(
                            selected = uiState.weightMeasurement == "kg",
                            onClick = { viewModel.setWeightMeasurement("kg") },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text(stringResource(R.string.weight_kg))
                        }
                    }
                }
            }

            NightsOutSection(title = stringResource(R.string.sex)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = uiState.sex == true,
                        onClick = { viewModel.setSex(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(stringResource(R.string.male))
                    }
                    SegmentedButton(
                        selected = uiState.sex == false,
                        onClick = { viewModel.setSex(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(stringResource(R.string.female))
                    }
                }
                if (uiState.sex == null) {
                    Text(
                        text = stringResource(R.string.sex_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            NightsOutSection(title = stringResource(R.string.appearance)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { onAppearanceChange(ThemeMode.LIGHT) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
                    ) {
                        Text(stringResource(R.string.appearance_light))
                    }
                    SegmentedButton(
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { onAppearanceChange(ThemeMode.DARK) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
                    ) {
                        Text(stringResource(R.string.appearance_dark))
                    }
                    SegmentedButton(
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onAppearanceChange(ThemeMode.SYSTEM) },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
                    ) {
                        Text(stringResource(R.string.appearance_system))
                    }
                }
            }

            NightsOutCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.bac_notification),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(R.string.bac_notification_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showBacNotification,
                        onCheckedChange = onToggleBacNotification
                    )
                }
            }

            NightsOutCard(onClick = onManageFavoritesRecents, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.manage_favorites_recents),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(R.string.manage_favorites_recents_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null
                    )
                }
            }

            NightsOutSection(title = stringResource(R.string.favorites)) {
                if (uiState.favorites.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_favorite_drinks),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(uiState.favorites, key = { it.id }) { drink ->
                            Card(
                                modifier = Modifier.clickable { drinkToRemove = drink },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            ) {
                                Text(
                                    text = drink.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { viewModel.saveProfile(ctx) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save_profile))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    drinkToRemove?.let { drink ->
        AlertDialog(
            onDismissRequest = { drinkToRemove = null },
            title = { Text(stringResource(R.string.remove_favorite_confirm, drink.name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeFavorite(drink)
                    drinkToRemove = null
                }) {
                    Text(stringResource(R.string.remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { drinkToRemove = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
