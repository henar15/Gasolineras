package com.example.gasolineras.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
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
    onCerrar: () -> Unit,
    /** null si el formulario de consentimiento no exige ofrecer esta opcion (o no hay anuncios). */
    onPrivacidadAnuncios: (() -> Unit)? = null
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

            FilaInterruptor(
                titulo = "Alto contraste",
                descripcion = "Colores con más contraste y barras opacas en lugar de translúcidas.",
                activo = ajustes.altoContraste,
                onChange = {
                    haptica.alternar(it)
                    onAltoContrasteChange(it)
                }
            )

            SeccionVehiculo(
                vehiculo = ajustes.vehiculo,
                onChange = { nuevo ->
                    if (nuevo != ajustes.vehiculo) haptica.paso()
                    onVehiculoChange(nuevo)
                }
            )

            SeccionBifuel(
                vehiculo = ajustes.vehiculo,
                onChange = { nuevo ->
                    if (nuevo != ajustes.vehiculo) haptica.paso()
                    onVehiculoChange(nuevo)
                }
            )

            if (onPrivacidadAnuncios != null) {
                OutlinedButton(onClick = onPrivacidadAnuncios, modifier = Modifier.fillMaxWidth()) {
                    Text("Privacidad de anuncios")
                }
            }

            SeccionCreditos()
        }
    }
}

/** Atribución de los logos de marca (los de Commons con CC BY-SA 4.0 la exigen). */
@Composable
private fun SeccionCreditos() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Créditos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            "Logos de marcas: propiedad de sus titulares; se muestran solo para identificar cada " +
                "gasolinera. Plenoil, Ballenoil, Petroprix y Agla: Wikimedia Commons, CC BY-SA 4.0. " +
                "Repsol, Cepsa, Moeve, Galp, Q8, Avia, DISA, Eroski y Tamoil: Wikimedia Commons. " +
                "Shell, Alcampo, Petronor y Plenergy: logo de su web oficial.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Toda la fila es pulsable (objetivo tactil grande) y TalkBack la anuncia como un interruptor. */
@Composable
private fun FilaInterruptor(titulo: String, descripcion: String, activo: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = activo, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = activo, onCheckedChange = null)
    }
}

@Composable
private fun SeccionBifuel(vehiculo: Vehiculo, onChange: (Vehiculo) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FilaInterruptor(
            titulo = "Coche bifuel (GLP)",
            descripcion = "Activa la comparativa con GLP y la autonomía con GLP en las rutas. Gasolina bifuel o diésel dual-fuel.",
            activo = vehiculo.bifuelGlp,
            onChange = { onChange(vehiculo.copy(bifuelGlp = it)) }
        )
        if (!vehiculo.bifuelGlp) return@Column

        Text("Combustible principal", style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Vehiculo.COMBUSTIBLES_BASE_GLP.forEach { c ->
                FilterChip(
                    selected = vehiculo.combustibleBase == c,
                    onClick = { onChange(vehiculo.conCombustibleBase(c)) },
                    label = { Text(c.etiqueta) }
                )
            }
        }

        val deposito = Vehiculo.RANGO_DEPOSITO_GLP
        FilaSlider(
            titulo = "Depósito de GLP",
            valor = "${vehiculo.litrosDepositoGlp} L",
            posicion = vehiculo.litrosDepositoGlp.toFloat(),
            rango = deposito.first.toFloat()..deposito.last.toFloat(),
            pasos = (deposito.last - deposito.first) / 5 - 1,
            onChange = { onChange(vehiculo.copy(litrosDepositoGlp = (it / 5).roundToInt() * 5)) }
        )

        if (vehiculo.esDualFuelDiesel) {
            // Un solo dato: cuanto gasoleo sustituye el GLP. El GLP que gasta sale de ahi por energia.
            val rango = Vehiculo.RANGO_SUSTITUCION
            val porcentaje = (vehiculo.sustitucionDiesel * 100).roundToInt()
            FilaSlider(
                titulo = "Gas\u00f3leo que sustituye el GLP",
                valor = "$porcentaje %",
                posicion = porcentaje.toFloat(),
                rango = (rango.start * 100).toFloat()..(rango.endInclusive * 100).toFloat(),
                // Pasos de 5 puntos.
                pasos = ((rango.endInclusive - rango.start) * 100 / 5).roundToInt() - 1,
                onChange = { onChange(vehiculo.copy(sustitucionDiesel = (it / 5).roundToInt() * 5 / 100.0)) }
            )
        } else {
            val consumo = Vehiculo.RANGO_CONSUMO_GLP
            FilaSlider(
                titulo = "Consumo solo con GLP",
                valor = "${formatearDecimal(vehiculo.consumoGlpL100, 1)} L/100 km",
                posicion = vehiculo.consumoGlpL100.toFloat(),
                rango = consumo.start.toFloat()..consumo.endInclusive.toFloat(),
                pasos = ((consumo.endInclusive - consumo.start) * 2).toInt() - 1,
                onChange = { onChange(vehiculo.copy(consumoGlpL100 = (it * 2).roundToInt() / 2.0)) }
            )
        }
        Text(
            "Autonom\u00eda con GLP: unos ${vehiculo.autonomiaGlpKm.roundToInt()} km " +
                "(el dep\u00f3sito se llena al 80 %). " +
                if (vehiculo.esDualFuelDiesel) {
                    "En modo mixto gasta unos ${formatearDecimal(vehiculo.baseEnModoGlpL100, 1)} L de gas\u00f3leo " +
                        "y ${formatearDecimal(vehiculo.glpL100, 1)} L de GLP cada 100 km (1 L de gas\u00f3leo " +
                        "equivale a unos 1,4 L de GLP). Si apuntas repostajes, se usar\u00e1 tu consumo real."
                } else {
                    "El consumo con gasolina es el de arriba."
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
            titulo = if (vehiculo.bifuelGlp) "Consumo solo con ${vehiculo.combustibleBase.nombreCorto}" else "Consumo",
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
