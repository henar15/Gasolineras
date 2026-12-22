package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.refuels_delete_description
import com.example.gasolineras.resources.refuels_row_date
import com.example.gasolineras.resources.refuels_row_full
import com.example.gasolineras.resources.refuels_row_km
import com.example.gasolineras.resources.refuels_row_partial
import com.example.gasolineras.resources.refuels_row_price
import com.example.gasolineras.resources.refuels_row_title
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** One recorded refuel: what was paid, the date, the price, the odometer and whether the tank was filled. */
@Composable
fun RefuelRow(refuel: Refuel, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val texts = LocalFormatTexts.current
    val date = remember(refuel.dateMs) {
        Instant.fromEpochMilliseconds(refuel.dateMs).toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    val details = listOfNotNull(
        stringResource(Res.string.refuels_row_date, date.day, date.month.number, date.year),
        stringResource(Res.string.refuels_row_price, formatDecimal(refuel.pricePerLiter, 3)),
        refuel.odometerKm?.let { stringResource(Res.string.refuels_row_km, it) },
        stringResource(if (refuel.full) Res.string.refuels_row_full else Res.string.refuels_row_partial)
    )
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.card, top = Spacing.item, bottom = Spacing.item),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                Text(
                    text = stringResource(
                        Res.string.refuels_row_title,
                        formatDecimal(refuel.amount, 2),
                        formatDecimal(refuel.liters, 2),
                        texts.fuelLabel(refuel.fuel)
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(Res.string.refuels_delete_description))
            }
        }
    }
}
