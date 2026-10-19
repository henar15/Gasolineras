@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.gasolineras.features.explore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.BRAND_OTHERS
import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.utils.formatDecimal
import kotlin.math.roundToInt

private const val MAX_PRICE_CAP = 2.5f
internal val RADII_KM: List<Int?> = listOf(5, 10, 25, 50, null)

@Composable
fun FiltersSheet(
    filters: Filters,
    availableBrands: List<String>,
    locationAvailable: Boolean,
    onRadiusChange: (Int?) -> Unit,
    onMaxPriceChange: (Double?) -> Unit,
    onOnly24hChange: (Boolean) -> Unit,
    onBrandToggle: (String) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Filtros", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Section(
                title = "Distancia m\u00e1xima (km)",
                help = if (locationAvailable) null else "Necesita tu ubicaci\u00f3n."
            ) {
                // Grupo de botones conectados (M3 Expressive): una sola eleccion entre pocas opciones.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    RADII_KM.forEachIndexed { i, radius ->
                        ToggleButton(
                            checked = radius == filters.radiusKm,
                            onCheckedChange = { onRadiusChange(radius) },
                            enabled = locationAvailable,
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                RADII_KM.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (radius == null) "Todas" else "$radius", maxLines = 1)
                        }
                    }
                }
            }

            Section(
                title = "Precio m\u00e1ximo",
                help = filters.maxPrice?.let { formatDecimal(it, 2) + " \u20ac/L" } ?: "Sin l\u00edmite"
            ) {
                Slider(
                    value = filters.maxPrice?.toFloat() ?: MAX_PRICE_CAP,
                    onValueChange = { v ->
                        onMaxPriceChange(
                            if (v >= MAX_PRICE_CAP - 0.001f) null else (v * 100).roundToInt() / 100.0
                        )
                    },
                    valueRange = 1.0f..MAX_PRICE_CAP,
                    steps = 29
                )
            }

            // Toda la fila es el objetivo tactil y TalkBack la anuncia como interruptor con su texto.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = filters.only24h, role = Role.Switch, onValueChange = onOnly24hChange)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Solo abiertas 24 horas", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = filters.only24h, onCheckedChange = null)
            }

            if (availableBrands.isNotEmpty()) {
                Section(
                    title = "Marca",
                    help = if (filters.brands.isEmpty()) "Todas" else "${filters.brands.size} seleccionadas"
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableBrands.forEach { brand ->
                            FilterChip(
                                selected = brand in filters.brands,
                                onClick = { onBrandToggle(brand) },
                                label = { Text(if (brand == BRAND_OTHERS) "Otras" else brand) }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) { Text("Limpiar") }
                Button(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Ver resultados") }
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    help: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (help != null) {
                Text(
                    help,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        content()
    }
}
