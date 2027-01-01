package com.wit.jasonfagerberg.nightsout.home.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wit.jasonfagerberg.nightsout.R
import com.wit.jasonfagerberg.nightsout.domain.BacCalculator
import com.wit.jasonfagerberg.nightsout.utils.Converter
import java.util.Locale

@Composable
fun BacInfoDialog(
    bacValue: Double,
    drinkingDuration: Double,
    standardDrinksConsumed: Double,
    onDismiss: () -> Unit
) {
    // Non-finite or negative inputs (e.g. an unconfigured profile) read as zero.
    val bac = if (bacValue.isFinite() && bacValue >= 0.0) bacValue else 0.0
    val duration = if (drinkingDuration.isFinite() && drinkingDuration >= 0.0) drinkingDuration else 0.0
    val standardDrinks =
        if (standardDrinksConsumed.isFinite() && standardDrinksConsumed >= 0.0) standardDrinksConsumed else 0.0
    val hoursToSober =
        ((bac - BacCalculator.SOBER_THRESHOLD) / BacCalculator.BAC_DECAY_PER_HOUR).coerceAtLeast(0.0)

    val converter = remember { Converter() }
    fun durationString(hours: Double): String {
        val (h, m) = converter.hoursAndMinuetsToTwoDigitStrings(converter.decimalTimeToHoursAndMinuets(hours))
        return "$h hours  $m min"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bac_info_title)) },
        text = {
            Column {
                Text(
                    stringResource(R.string.bac_info_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                BacInfoRow(stringResource(R.string.bac_level), String.format(Locale.US, "%.2f%%", bac))
                BacInfoRow(stringResource(R.string.drinking_duration), durationString(duration))
                BacInfoRow(
                    stringResource(R.string.standard_drinks_consumed),
                    String.format(Locale.US, "%.2f drinks", standardDrinks)
                )
                BacInfoRow(stringResource(R.string.time_to_sober), durationString(hoursToSober))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dismiss))
            }
        }
    )
}

@Composable
private fun BacInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
