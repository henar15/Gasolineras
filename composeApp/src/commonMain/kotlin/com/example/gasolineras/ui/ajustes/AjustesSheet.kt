package com.example.gasolineras.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.ModoTema
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.formatearDecimal
import kotlin.math.roundToInt

private val ETIQUETAS = mapOf(
    ModoTema.SISTEMA to "Sistema",
    ModoTema.CLARO to "Claro",
    ModoTema.OSCURO to "Oscuro"
)

@Composable
fun AjustesSheet(
    ajustes: Ajustes,
    onModoTemaChange: (ModoTema) -> Unit,
    onAltoContrasteChange: (Boolean) -> Unit,
    onVehiculoChange: (Vehiculo) -> Unit,
    onCerrar: () -> Unit
) {
    val haptica = rememberHaptica()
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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Ajustes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tema", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    ModoTema.entries.forEachIndexed { i, modo ->
                        ToggleButton(
                            checked = ajustes.modoTema == modo,
                            onCheckedChange = {
                                haptica.seleccion()
                                onModoTemaChange(modo)
                            },
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                ModoTema.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(ETIQUETAS.getValue(modo), maxLines = 1)
                        }
                    }
                }
            }

            // Toda la fila es pulsable (objetivo tactil grande) y TalkBack la anuncia como un interruptor.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = ajustes.altoContraste,
                        role = Role.Switch,
                        onValueChange = {
                            haptica.alternar(it)
                            onAltoContrasteChange(it)
                        }
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 16.dp)) {
                    Text("Alto contraste", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Colores con m\u00e1s contraste y barras opacas en lugar de transl\u00facidas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = ajustes.altoContraste, onCheckedChange = null)
            }

            SeccionVehiculo(
                vehiculo = ajustes.vehiculo,
                onChange = { nuevo ->
                    if (nuevo != ajustes.vehiculo) haptica.paso()
                    onVehiculoChange(nuevo)
                }
            )
        }
    }
}

@Composable
private fun SeccionVehiculo(vehiculo: Vehiculo, onChange: (Vehiculo) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Tu coche", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            "Se usa para calcular el ahorro por dep\u00f3sito y el orden \u00abEquilibrada\u00bb.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val deposito = Vehiculo.RANGO_DEPOSITO
        FilaSlider(
            titulo = "Dep\u00f3sito",
            valor = "${vehiculo.litrosDeposito} L",
            posicion = vehiculo.litrosDeposito.toFloat(),
            rango = deposito.first.toFloat()..deposito.last.toFloat(),
            // Pasos de 5 L.
            pasos = (deposito.last - deposito.first) / 5 - 1,
            onChange = { onChange(vehiculo.copy(litrosDeposito = it.roundToInt())) }
        )

        val consumo = Vehiculo.RANGO_CONSUMO
        FilaSlider(
            titulo = "Consumo",
            valor = "${formatearDecimal(vehiculo.consumoL100, 1)} L/100 km",
            posicion = vehiculo.consumoL100.toFloat(),
            rango = consumo.start.toFloat()..consumo.endInclusive.toFloat(),
            // Pasos de 0,5 L/100 km.
            pasos = ((consumo.endInclusive - consumo.start) * 2).toInt() - 1,
            onChange = { onChange(vehiculo.copy(consumoL100 = (it * 2).roundToInt() / 2.0)) }
        )
    }
}

@Composable
private fun FilaSlider(
    titulo: String,
    valor: String,
    posicion: Float,
    rango: ClosedFloatingPointRange<Float>,
    pasos: Int,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(valor, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = posicion,
            onValueChange = onChange,
            valueRange = rango,
            steps = pasos,
            // TalkBack anuncia "Dep\u00f3sito, 50 L" en vez de un porcentaje.
            modifier = Modifier.semantics { stateDescription = valor; contentDescription = titulo }
        )
    }
}
