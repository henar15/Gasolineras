package com.example.gasolineras.features.garage.ui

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.theme.components.toDecimalText
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.utils.deduceLiters
import com.example.gasolineras.core.utils.formatDecimal
import kotlin.time.Clock

private val QUICK_AMOUNTS = listOf(20, 30, 50, 70)

@Composable
fun NewRefuelSheet(
    options: List<FuelType>,
    last: Refuel?,
    suggestedPrice: Double? = null,
    stationName: String? = null,
    onSave: (Refuel) -> Unit,
    onClose: () -> Unit
) {
    val haptics = rememberHaptics()
    val clock = LocalClock.current
    var fuel by rememberSaveable {
        mutableStateOf(last?.fuel?.takeIf { it in options } ?: options.first())
    }

    val initialPrice = suggestedPrice ?: last?.pricePerLiter
    var priceText by rememberSaveable {
        mutableStateOf(initialPrice?.let { formatDecimal(it, 3) } ?: "")
    }
    var amountText by rememberSaveable { mutableStateOf("") }
    var litersText by rememberSaveable { mutableStateOf("") }
    var kmText by rememberSaveable { mutableStateOf("") }
    var full by rememberSaveable { mutableStateOf(true) }

    fun recomputeLitersFromAmount(newAmount: String, currentPrice: String) {
        val amt = newAmount.toDecimalText()
        val p = currentPrice.toDecimalText()
        if (amt != null && amt > 0 && p != null && p > 0) {
            val l = deduceLiters(amt, p)
            litersText = formatDecimal(l, 2)
        }
    }

    fun recomputeAmountFromLiters(newLiters: String, currentPrice: String) {
        val l = newLiters.toDecimalText()
        val p = currentPrice.toDecimalText()
        if (l != null && l > 0 && p != null && p > 0) {
            amountText = formatDecimal(l * p, 2)
        }
    }

    val p = priceText.toDecimalText()?.takeIf { it > 0 }
    val l = litersText.toDecimalText()?.takeIf { it > 0 }
    val k = kmText.trim().toIntOrNull()
    val valid = l != null && p != null && (kmText.isBlank() || k != null)

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Nuevo repostaje",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Fuel selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Combustible",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { c ->
                        FilterChip(
                            selected = fuel == c,
                            onClick = { fuel = c },
                            label = { Text(c.label) },
                            shape = CircleShape
                        )
                    }
                }
            }

            if (stationName != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "Estación: $stationName",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Quick amount shortcuts
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Importe pagado",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_AMOUNTS.forEach { amt ->
                        val selectedItem = amountText == amt.toString()
                        FilterChip(
                            selected = selectedItem,
                            onClick = {
                                haptics.selection()
                                amountText = amt.toString()
                                recomputeLitersFromAmount(amountText, priceText)
                            },
                            label = { Text("$amt €") },
                            shape = CircleShape
                        )
                    }
                }
            }

            // Amount and Price/L field
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        recomputeLitersFromAmount(it, priceText)
                    },
                    label = { Text("Total (€)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        if (amountText.isNotBlank()) {
                            recomputeLitersFromAmount(amountText, it)
                        } else if (litersText.isNotBlank()) {
                            recomputeAmountFromLiters(litersText, it)
                        }
                    },
                    label = { Text("Precio (€/L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            // Computed / editable Liters field
            OutlinedTextField(
                value = litersText,
                onValueChange = {
                    litersText = it
                    recomputeAmountFromLiters(it, priceText)
                },
                label = { Text("Litros (L)") },
                supportingText = {
                    Text("Calculado automáticamente; puedes corregirlo con el ticket")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Odometer
            OutlinedTextField(
                value = kmText,
                onValueChange = { kmText = it.filter(Char::isDigit) },
                label = { Text("Cuentakilómetros (km)") },
                placeholder = {
                    last?.odometerKm?.let { Text("Último registrado: $it km") }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            // Full Tank switch
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Depósito lleno", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Necesario para calcular consumo real exacto",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = full, onCheckedChange = { full = it })
                }
            }

            // Action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }

                Button(
                    enabled = valid,
                    onClick = {
                        val now = clock.now().toEpochMilliseconds()
                        haptics.confirm()
                        onSave(
                            Refuel(
                                id = now,
                                dateMs = now,
                                fuel = fuel,
                                liters = l ?: return@Button,
                                pricePerLiter = p ?: return@Button,
                                odometerKm = k,
                                full = full,
                                station = stationName
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}
