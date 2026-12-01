package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.rememberFullSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.SwitchRow
import com.example.gasolineras.features.garage.domain.RefuelDraft
import com.example.gasolineras.features.garage.ui.RefuelsEvent
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_cancel
import com.example.gasolineras.resources.action_save
import com.example.gasolineras.resources.refuels_amount_label
import com.example.gasolineras.resources.refuels_full_note
import com.example.gasolineras.resources.refuels_full_title
import com.example.gasolineras.resources.refuels_fuel_label
import com.example.gasolineras.resources.refuels_liters_field
import com.example.gasolineras.resources.refuels_liters_hint
import com.example.gasolineras.resources.refuels_new_title
import com.example.gasolineras.resources.refuels_odometer_field
import com.example.gasolineras.resources.refuels_odometer_last
import com.example.gasolineras.resources.refuels_price_field
import com.example.gasolineras.resources.refuels_quick_amount
import com.example.gasolineras.resources.refuels_total_field
import org.jetbrains.compose.resources.stringResource

private val QUICK_AMOUNTS = listOf(20, 30, 50, 70)

/** The form to record a refuel. It only shows the [draft]; every change goes out as an event. */
@Composable
fun NewRefuelSheet(
    draft: RefuelDraft,
    fuelOptions: List<FuelType>,
    lastOdometerKm: Int?,
    onEvent: (RefuelsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    ModalBottomSheet(
        onDismissRequest = { onEvent(RefuelsEvent.NewRefuelDismissed) },
        modifier = modifier,
        sheetState = rememberFullSheetState(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen)
                .padding(bottom = Spacing.section),
            verticalArrangement = Arrangement.spacedBy(Spacing.block)
        ) {
            Text(text = stringResource(Res.string.refuels_new_title), style = MaterialTheme.typography.titleLarge)
            FuelSelector(draft.fuel, fuelOptions) { onEvent(RefuelsEvent.FuelSelected(it)) }
            QuickAmounts(draft.amountText) {
                haptics.selection()
                onEvent(RefuelsEvent.AmountChanged(it))
            }
            AmountAndPrice(draft, onEvent)
            DecimalField(
                value = draft.litersText,
                label = stringResource(Res.string.refuels_liters_field),
                onChange = { onEvent(RefuelsEvent.LitersChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                supporting = stringResource(Res.string.refuels_liters_hint)
            )
            OutlinedTextField(
                value = draft.odometerText,
                onValueChange = { onEvent(RefuelsEvent.OdometerChanged(it)) },
                label = { Text(stringResource(Res.string.refuels_odometer_field)) },
                placeholder = { lastOdometerKm?.let { Text(stringResource(Res.string.refuels_odometer_last, it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                SwitchRow(
                    title = stringResource(Res.string.refuels_full_title),
                    description = stringResource(Res.string.refuels_full_note),
                    active = draft.full,
                    onChange = { onEvent(RefuelsEvent.FullTankChanged(it)) },
                    modifier = Modifier.padding(horizontal = Spacing.card)
                )
            }
            Actions(
                saveEnabled = draft.isValid,
                onCancel = { onEvent(RefuelsEvent.NewRefuelDismissed) },
                onSave = {
                    haptics.confirm()
                    onEvent(RefuelsEvent.NewRefuelSaved)
                }
            )
        }
    }
}

@Composable
private fun FuelSelector(selected: FuelType, options: List<FuelType>, onSelect: (FuelType) -> Unit) {
    val texts = LocalFormatTexts.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
        FieldLabel(stringResource(Res.string.refuels_fuel_label))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
            options.forEach { fuel ->
                FilterChip(
                    selected = selected == fuel,
                    onClick = { onSelect(fuel) },
                    label = { Text(texts.fuelLabel(fuel)) },
                    shape = CircleShape
                )
            }
        }
    }
}

@Composable
private fun QuickAmounts(amountText: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
        FieldLabel(stringResource(Res.string.refuels_amount_label))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
            QUICK_AMOUNTS.forEach { amount ->
                FilterChip(
                    selected = amountText == amount.toString(),
                    onClick = { onSelect(amount.toString()) },
                    label = { Text(stringResource(Res.string.refuels_quick_amount, amount)) },
                    shape = CircleShape
                )
            }
        }
    }
}

@Composable
private fun AmountAndPrice(draft: RefuelDraft, onEvent: (RefuelsEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.group)) {
        DecimalField(
            value = draft.amountText,
            label = stringResource(Res.string.refuels_total_field),
            onChange = { onEvent(RefuelsEvent.AmountChanged(it)) },
            modifier = Modifier.weight(1f)
        )
        DecimalField(
            value = draft.priceText,
            label = stringResource(Res.string.refuels_price_field),
            onChange = { onEvent(RefuelsEvent.PriceChanged(it)) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DecimalField(
    value: String,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        supportingText = supporting?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
private fun Actions(saveEnabled: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.item),
        horizontalArrangement = Arrangement.spacedBy(Spacing.group)
    ) {
        TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
            Text(stringResource(Res.string.action_cancel))
        }
        Button(enabled = saveEnabled, onClick = onSave, modifier = Modifier.weight(1f)) {
            Text(stringResource(Res.string.action_save))
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
