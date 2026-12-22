package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.readableSchedule
import com.example.gasolineras.features.stationdetail.domain.PRICE_TOLERANCE
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.detail_all_prices
import com.example.gasolineras.resources.detail_all_prices_hint
import com.example.gasolineras.resources.detail_schedule
import com.example.gasolineras.resources.detail_source
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

// ------------------------------------------------------------ price table

/** One fuel of the table: its name, the arrow against the province average and its price; [highlighted] is shown. */
@Composable
private fun PriceRow(
    type: FuelType,
    price: Double,
    highlighted: Boolean,
    arrow: Pair<ImageVector, Color>?,
    onClick: () -> Unit
) {
    val texts = LocalFormatTexts.current
    val background = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val rowColor = if (highlighted) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val rowStyle = if (highlighted) MaterialTheme.typography.bodyLargeEmphasized else MaterialTheme.typography.bodyLarge
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .selectable(selected = highlighted, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.card, vertical = Spacing.group),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            texts.fuelLabel(type),
            style = rowStyle,
            color = rowColor,
            modifier = Modifier.weight(1f)
        )
        arrow?.let { (icon, color) ->
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(
            formatPrice(price, type),
            style = rowStyle,
            color = rowColor
        )
    }
}

@Composable
internal fun PriceTable(
    station: Station,
    selectedItem: FuelType,
    averages: Map<FuelType, ProvincialAverage?>,
    onSelection: (FuelType) -> Unit
) {
    val haptics = rememberHaptics()
    val p = LocalPriceColors.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(vertical = Spacing.item)) {
            Text(
                stringResource(Res.string.detail_all_prices),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.padding(horizontal = Spacing.card, vertical = Spacing.item).semantics { heading() }
            )
            Text(
                stringResource(Res.string.detail_all_prices_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Spacing.card, end = Spacing.card, bottom = Spacing.group)
            )
            val rows = station.prices.entries.sortedBy { it.key.ordinal }
            Column(Modifier.selectableGroup()) {
                rows.forEachIndexed { i, (type, price) ->
                    val highlighted = type == selectedItem
                    val average = averages[type]?.average
                    val arrow = when {
                        average == null || abs(price - average) < PRICE_TOLERANCE -> null
                        price < average -> Icons.Filled.KeyboardArrowDown to p.cheap
                        else -> Icons.Filled.KeyboardArrowUp to p.expensive
                    }
                    PriceRow(type, price, highlighted, arrow) {
                        if (!highlighted) haptics.selection()
                        onSelection(type)
                    }
                    if (i < rows.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = Spacing.card),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------- reference

@Composable
internal fun ReferenceInfo(station: Station, date: String) {
    val texts = LocalFormatTexts.current
    // "Abierto 24 h" is already said by the header chip. Exact comparison (L-D:24H): a schedule with some 24 h range
    // still has detail to show.
    val schedule = readableSchedule(station.schedule, texts)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
        if (schedule != texts.scheduleOpen24h) {
            Text(
                stringResource(Res.string.detail_schedule),
                style = MaterialTheme.typography.titleSmallEmphasized
            )
            Text(schedule, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            stringResource(Res.string.detail_source, date),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
