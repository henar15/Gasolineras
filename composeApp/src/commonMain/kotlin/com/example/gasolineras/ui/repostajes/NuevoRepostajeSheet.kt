package com.example.gasolineras.ui.repostajes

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
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Repostaje
import com.example.gasolineras.ui.componentes.aDecimal
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.deducirLitros
import com.example.gasolineras.ui.format.formatearDecimal
import kotlin.time.Clock

private val IMPORTES_RAPIDOS = listOf(20, 30, 50, 70)

@Composable
fun NuevoRepostajeSheet(
    opciones: List<Combustible>,
    ultimo: Repostaje?,
    precioSugerido: Double? = null,
    nombreGasolinera: String? = null,
    onGuardar: (Repostaje) -> Unit,
    onCerrar: () -> Unit
) {
    val haptica = rememberHaptica()
    var combustible by rememberSaveable {
        mutableStateOf(ultimo?.combustible?.takeIf { it in opciones } ?: opciones.first())
    }

    val precioInicial = precioSugerido ?: ultimo?.precioLitro
    var precioTexto by rememberSaveable {
        mutableStateOf(precioInicial?.let { formatearDecimal(it, 3) } ?: "")
    }
    var importeTexto by rememberSaveable { mutableStateOf("") }
    var litrosTexto by rememberSaveable { mutableStateOf("") }
    var kmTexto by rememberSaveable { mutableStateOf("") }
    var lleno by rememberSaveable { mutableStateOf(true) }

    fun recalcularLitrosDesdeImporte(nuevoImporte: String, precioActual: String) {
        val imp = nuevoImporte.aDecimal()
        val p = precioActual.aDecimal()
        if (imp != null && imp > 0 && p != null && p > 0) {
            val l = deducirLitros(imp, p)
            litrosTexto = formatearDecimal(l, 2)
        }
    }

    fun recalcularImporteDesdeLitros(nuevosLitros: String, precioActual: String) {
        val l = nuevosLitros.aDecimal()
        val p = precioActual.aDecimal()
        if (l != null && l > 0 && p != null && p > 0) {
            importeTexto = formatearDecimal(l * p, 2)
        }
    }

    val p = precioTexto.aDecimal()?.takeIf { it > 0 }
    val l = litrosTexto.aDecimal()?.takeIf { it > 0 }
    val k = kmTexto.trim().toIntOrNull()
    val valido = l != null && p != null && (kmTexto.isBlank() || k != null)

    ModalBottomSheet(
        onDismissRequest = onCerrar,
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

            // Selector de combustible
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Combustible",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    opciones.forEach { c ->
                        FilterChip(
                            selected = combustible == c,
                            onClick = { combustible = c },
                            label = { Text(c.etiqueta) },
                            shape = CircleShape
                        )
                    }
                }
            }

            if (nombreGasolinera != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "Estación: $nombreGasolinera",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Atajos de importe rápido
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
                    IMPORTES_RAPIDOS.forEach { imp ->
                        val seleccionado = importeTexto == imp.toString()
                        FilterChip(
                            selected = seleccionado,
                            onClick = {
                                haptica.seleccion()
                                importeTexto = imp.toString()
                                recalcularLitrosDesdeImporte(importeTexto, precioTexto)
                            },
                            label = { Text("$imp €") },
                            shape = CircleShape
                        )
                    }
                }
            }

            // Campo de Importe y Precio/L
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = importeTexto,
                    onValueChange = {
                        importeTexto = it
                        recalcularLitrosDesdeImporte(it, precioTexto)
                    },
                    label = { Text("Total (€)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = precioTexto,
                    onValueChange = {
                        precioTexto = it
                        if (importeTexto.isNotBlank()) {
                            recalcularLitrosDesdeImporte(importeTexto, it)
                        } else if (litrosTexto.isNotBlank()) {
                            recalcularImporteDesdeLitros(litrosTexto, it)
                        }
                    },
                    label = { Text("Precio (€/L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            // Campo de Litros calculados / editables
            OutlinedTextField(
                value = litrosTexto,
                onValueChange = {
                    litrosTexto = it
                    recalcularImporteDesdeLitros(it, precioTexto)
                },
                label = { Text("Litros (L)") },
                supportingText = {
                    Text("Calculado automáticamente; puedes corregirlo con el ticket")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Cuentakilómetros
            OutlinedTextField(
                value = kmTexto,
                onValueChange = { kmTexto = it.filter(Char::isDigit) },
                label = { Text("Cuentakilómetros (km)") },
                placeholder = {
                    ultimo?.kmCuentakilometros?.let { Text("Último registrado: $it km") }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            // Switch Depósito Lleno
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
                    Switch(checked = lleno, onCheckedChange = { lleno = it })
                }
            }

            // Botones de acción
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onCerrar,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }

                Button(
                    enabled = valido,
                    onClick = {
                        val ahora = Clock.System.now().toEpochMilliseconds()
                        haptica.confirmar()
                        onGuardar(
                            Repostaje(
                                id = ahora,
                                fechaMs = ahora,
                                combustible = combustible,
                                litros = l ?: return@Button,
                                precioLitro = p ?: return@Button,
                                kmCuentakilometros = k,
                                lleno = lleno,
                                gasolinera = nombreGasolinera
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
