package com.wit.jasonfagerberg.nightsout.log.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wit.jasonfagerberg.nightsout.models.Drink
import java.util.Locale

@Composable
fun DrinkCard(drink: Drink) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = drink.name,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "ABV: ${String.format(Locale.US, "%.1f", drink.abv)}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "${String.format(Locale.US, "%.1f", drink.amount)} ${drink.measurement}",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
