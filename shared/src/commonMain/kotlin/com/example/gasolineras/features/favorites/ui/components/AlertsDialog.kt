package com.example.gasolineras.features.favorites.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.utils.toDecimalText
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_cancel
import com.example.gasolineras.resources.action_save
import com.example.gasolineras.resources.favorites_dialog_note
import com.example.gasolineras.resources.favorites_dialog_remove
import com.example.gasolineras.resources.favorites_dialog_threshold
import com.example.gasolineras.resources.favorites_dialog_title
import com.example.gasolineras.resources.favorites_dialog_today
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_MARGIN = 0.02
private const val DECIMALS = 3

/** Edits the alert of a favorite: fuel and the price below which to be notified. */
@Composable
internal fun AlertsDialog(
    f: Favorite,
    station: Station?,
    onSave: (Favorite) -> Unit,
    onClose: () -> Unit
) {
    val haptics = rememberHaptics()
    var fuel by remember { mutableStateOf(f.fuel) }
    val today = station?.prices?.get(fuel)
    // By default, 2 cents below today's price.
    var text by remember(fuel) {
        mutableStateOf(
            f.threshold?.takeIf { fuel == f.fuel }?.let { formatDecimal(it, DECIMALS) }
                ?: today?.let { formatDecimal(it - DEFAULT_MARGIN, DECIMALS) }.orEmpty()
        )
    }
    val threshold = text.toDecimalText()?.takeIf { it > 0 }
    val options: List<FuelType> = station?.prices?.keys?.sortedBy { it.ordinal } ?: listOf(f.fuel)

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.favorites_dialog_title)) },
        text = {
            ThresholdFields(
                options = options,
                fuel = fuel,
                onFuel = { fuel = it },
                today = today,
                text = text,
                onText = { text = it },
                invalid = text.isNotEmpty() && threshold == null
            )
        },
        confirmButton = {
            TextButton(
                enabled = threshold != null,
                onClick = {
                    haptics.confirm()
                    onSave(f.copy(fuel = fuel, threshold = threshold))
                }
            ) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (f.threshold != null) {
                    TextButton(onClick = {
                        haptics.confirm()
                        onSave(f.copy(threshold = null))
                    }) { Text(stringResource(Res.string.favorites_dialog_remove)) }
                }
                TextButton(onClick = onClose) { Text(stringResource(Res.string.action_cancel)) }
            }
        }
    )
}

@Composable
private fun ThresholdFields(
    options: List<FuelType>,
    fuel: FuelType,
    onFuel: (FuelType) -> Unit,
    today: Double?,
    text: String,
    onText: (String) -> Unit,
    invalid: Boolean
) {
    val texts = LocalFormatTexts.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
        if (options.size > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
                options.forEach { option ->
                    FilterChip(
                        selected = fuel == option,
                        onClick = { onFuel(option) },
                        label = { Text(texts.fuelLabel(option)) }
                    )
                }
            }
        }
        today?.let {
            Text(
                stringResource(Res.string.favorites_dialog_today, formatPrice(it, fuel)),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        OutlinedTextField(
            value = text,
            onValueChange = onText,
            label = { Text(stringResource(Res.string.favorites_dialog_threshold, fuel.priceUnit.symbol)) },
            isError = invalid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
        )
        Text(
            stringResource(Res.string.favorites_dialog_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
