@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.gasolineras.ui.list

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
import com.example.gasolineras.domain.util.MARCA_OTRAS
import com.example.gasolineras.ui.format.formatearDecimal
import kotlin.math.roundToInt

private const val PRECIO_TOPE = 2.5f
internal val RADIOS_KM: List<Int?> = listOf(5, 10, 25, 50, null)

@Composable
fun FiltrosSheet(
    filtros: Filtros,
    marcasDisponibles: List<String>,
    ubicacionDisponible: Boolean,
    onRadioChange: (Int?) -> Unit,
    onPrecioMaxChange: (Double?) -> Unit,
    onSolo24hChange: (Boolean) -> Unit,
    onMarcaToggle: (String) -> Unit,
    onLimpiar: () -> Unit,
    onCerrar: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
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

            Seccion(
                titulo = "Distancia m\u00e1xima (km)",
                ayuda = if (ubicacionDisponible) null else "Necesita tu ubicaci\u00f3n."
            ) {
                // Grupo de botones conectados (M3 Expressive): una sola eleccion entre pocas opciones.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    RADIOS_KM.forEachIndexed { i, radio ->
                        ToggleButton(
                            checked = radio == filtros.radioKm,
                            onCheckedChange = { onRadioChange(radio) },
                            enabled = ubicacionDisponible,
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                RADIOS_KM.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (radio == null) "Todas" else "$radio", maxLines = 1)
                        }
                    }
                }
            }

            Seccion(
                titulo = "Precio m\u00e1ximo",
                ayuda = filtros.precioMax?.let { formatearDecimal(it, 2) + " \u20ac/L" } ?: "Sin l\u00edmite"
            ) {
                Slider(
                    value = filtros.precioMax?.toFloat() ?: PRECIO_TOPE,
                    onValueChange = { v ->
                        onPrecioMaxChange(
                            if (v >= PRECIO_TOPE - 0.001f) null else (v * 100).roundToInt() / 100.0
                        )
                    },
                    valueRange = 1.0f..PRECIO_TOPE,
                    steps = 29
                )
            }

            // Toda la fila es el objetivo tactil y TalkBack la anuncia como interruptor con su texto.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = filtros.solo24h, role = Role.Switch, onValueChange = onSolo24hChange)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Solo abiertas 24 horas", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = filtros.solo24h, onCheckedChange = null)
            }

            if (marcasDisponibles.isNotEmpty()) {
                Seccion(
                    titulo = "Marca",
                    ayuda = if (filtros.marcas.isEmpty()) "Todas" else "${filtros.marcas.size} seleccionadas"
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        marcasDisponibles.forEach { marca ->
                            FilterChip(
                                selected = marca in filtros.marcas,
                                onClick = { onMarcaToggle(marca) },
                                label = { Text(if (marca == MARCA_OTRAS) "Otras" else marca) }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onLimpiar, modifier = Modifier.weight(1f)) { Text("Limpiar") }
                Button(onClick = onCerrar, modifier = Modifier.weight(1f)) { Text("Ver resultados") }
            }
        }
    }
}

@Composable
private fun Seccion(
    titulo: String,
    ayuda: String? = null,
    contenido: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (ayuda != null) {
                Text(
                    ayuda,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        contenido()
    }
}
