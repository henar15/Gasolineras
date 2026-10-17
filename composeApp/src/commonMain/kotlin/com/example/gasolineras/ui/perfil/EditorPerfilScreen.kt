package com.example.gasolineras.ui.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.gasolineras.domain.model.LONGITUD_MAX_NOMBRE_PERFIL
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.TipoVehiculo
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.model.perfilInicial
import com.example.gasolineras.platform.ManejarAtras
import com.example.gasolineras.ui.ajustes.FilaInterruptor
import com.example.gasolineras.ui.componentes.ChipCombustible
import com.example.gasolineras.ui.componentes.PantallaHerramienta
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.list.FilaCombustibles
import com.example.gasolineras.ui.list.Orden
import com.example.gasolineras.ui.list.RADIOS_KM
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json

/** El borrador sobrevive a rotar y a que el sistema mate la actividad (PerfilCoche es serializable). */
private val SaverPerfil: Saver<PerfilCoche, String> = Saver(
    save = { Json.encodeToString(PerfilCoche.serializer(), it) },
    restore = { Json.decodeFromString(PerfilCoche.serializer(), it) }
)

/**
 * Edita un perfil (coche + con qué arranca Explorar) o crea uno si [perfil] es null.
 * Nada se guarda hasta pulsar "Guardar"; salir con cambios pide confirmación.
 */
@Composable
fun EditorPerfilScreen(
    perfil: PerfilCoche?,
    bifuelInicial: Boolean = false,
    puedeBorrar: Boolean,
    onGuardar: (PerfilCoche) -> Unit,
    onBorrar: () -> Unit,
    onBack: () -> Unit
) {
    val haptica = rememberHaptica()
    val original = remember { perfil ?: perfilInicial(Vehiculo(), "").copy(nombre = "") }
    var borrador by rememberSaveable(stateSaver = SaverPerfil) { mutableStateOf(
            if (bifuelInicial) original.copy(vehiculo = original.vehiculo.copy(bifuelGlp = true)) else original
        )
    }
    var confirmarDescartar by rememberSaveable { mutableStateOf(false) }
    var confirmarBorrar by rememberSaveable { mutableStateOf(false) }

    val hayCambios = borrador != original
    val nombreValido = borrador.nombre.isNotBlank()
    // Guardar, borrar y salir se atienden una sola vez: un doble toque rápido crearía dos perfiles y
    // haría popBackStack dos veces (sacando también la pantalla de debajo).
    var hecho by remember { mutableStateOf(false) }
    fun unaVez(accion: () -> Unit) {
        if (hecho) return
        hecho = true
        accion()
    }
    val salir = { if (hayCambios) confirmarDescartar = true else unaVez(onBack) }
    ManejarAtras(activo = hayCambios) { confirmarDescartar = true }

    PantallaHerramienta(
        titulo = if (perfil == null) "Nuevo coche" else "Editar coche",
        onBack = salir,
        acciones = {
            TextButton(
                enabled = nombreValido,
                onClick = {
                    unaVez {
                        haptica.confirmar()
                        onGuardar(borrador.copy(nombre = borrador.nombre.trim()))
                        onBack()
                    }
                }
            ) { Text("Guardar") }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            OutlinedTextField(
                value = borrador.nombre,
                onValueChange = { borrador = borrador.copy(nombre = it.take(LONGITUD_MAX_NOMBRE_PERFIL)) },
                label = { Text("Nombre") },
                placeholder = { Text("Por ejemplo, Furgo") },
                singleLine = true,
                isError = !nombreValido,
                supportingText = {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            if (nombreValido) "" else "Ponle un nombre para guardarlo",
                            modifier = Modifier.weight(1f)
                        )
                        Text("${borrador.nombre.length}/$LONGITUD_MAX_NOMBRE_PERFIL")
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Seccion("Tipo") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.selectableGroup()
                ) {
                    TipoVehiculo.entries.forEach { tipo ->
                        ChipCombustible(
                            texto = etiquetaDe(tipo),
                            seleccionado = borrador.tipo == tipo,
                            sobreMapa = false,
                            seguirAlMarcarse = false,
                            onClick = {
                                if (borrador.tipo != tipo) {
                                    haptica.seleccion()
                                    borrador = borrador.copy(tipo = tipo)
                                }
                            }
                        )
                    }
                }
            }

            Seccion("Combustible habitual") {
                FilaCombustibles(
                    seleccionado = borrador.busqueda.combustible,
                    sobreMapa = false,
                    onChange = {
                        haptica.seleccion()
                        borrador = borrador.copy(busqueda = borrador.busqueda.copy(combustible = it))
                    }
                )
            }

            SeccionVehiculo(
                vehiculo = borrador.vehiculo,
                onChange = { nuevo ->
                    if (nuevo != borrador.vehiculo) haptica.paso()
                    borrador = borrador.copy(vehiculo = nuevo)
                }
            )

            SeccionBifuel(
                vehiculo = borrador.vehiculo,
                onChange = { nuevo ->
                    if (nuevo != borrador.vehiculo) haptica.paso()
                    borrador = borrador.copy(vehiculo = nuevo)
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Al abrir la app", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Seccion("Orden") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.selectableGroup()
                    ) {
                        Orden.entries.forEach { orden ->
                            ChipCombustible(
                                texto = orden.etiqueta,
                                seleccionado = borrador.busqueda.orden == orden,
                                sobreMapa = false,
                                seguirAlMarcarse = false,
                                onClick = {
                                    if (borrador.busqueda.orden != orden) {
                                        haptica.seleccion()
                                        borrador = borrador.copy(busqueda = borrador.busqueda.copy(orden = orden))
                                    }
                                }
                            )
                        }
                    }
                }
                Seccion("Distancia máxima") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.selectableGroup()
                    ) {
                        RADIOS_KM.forEach { radio ->
                            ChipCombustible(
                                texto = if (radio == null) "Todas" else "$radio km",
                                seleccionado = borrador.busqueda.radioKm == radio,
                                sobreMapa = false,
                                seguirAlMarcarse = false,
                                onClick = {
                                    if (borrador.busqueda.radioKm != radio) {
                                        haptica.seleccion()
                                        borrador = borrador.copy(busqueda = borrador.busqueda.copy(radioKm = radio))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (perfil != null) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        enabled = puedeBorrar,
                        onClick = { confirmarBorrar = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Borrar este coche") }
                    if (!puedeBorrar) {
                        Text(
                            "Es tu único coche: siempre tiene que quedar uno.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmarDescartar) {
        AlertDialog(
            onDismissRequest = { confirmarDescartar = false },
            title = { Text("¿Descartar cambios?") },
            text = { Text("Lo que has cambiado en este coche no se guardará.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDescartar = false
                    unaVez(onBack)
                }) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDescartar = false }) { Text("Seguir editando") }
            }
        )
    }

    if (confirmarBorrar && perfil != null) {
        AlertDialog(
            onDismissRequest = { confirmarBorrar = false },
            title = { Text("¿Borrar «${perfil.nombre}»?") },
            text = { Text("Se borran su coche y sus preferencias de búsqueda. No se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarBorrar = false
                        unaVez {
                            haptica.confirmar()
                            onBorrar()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Borrar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrar = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = MaterialTheme.typography.bodyLarge)
        contenido()
    }
}

/** Depósito y consumo. Se usan para el ahorro por depósito y el orden «Equilibrada». */
@Composable
internal fun SeccionVehiculo(vehiculo: Vehiculo, onChange: (Vehiculo) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Se usa para calcular el ahorro por depósito y el orden «Equilibrada».",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val deposito = Vehiculo.RANGO_DEPOSITO
        FilaSlider(
            titulo = "Depósito",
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
internal fun SeccionBifuel(vehiculo: Vehiculo, onChange: (Vehiculo) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FilaInterruptor(
            titulo = "Coche bifuel (GLP)",
            descripcion = "Activa la comparativa con GLP y la autonomía con GLP en las rutas. Gasolina bifuel o diésel dual-fuel.",
            activo = vehiculo.bifuelGlp,
            onChange = { onChange(vehiculo.copy(bifuelGlp = it)) }
        )
        if (!vehiculo.bifuelGlp) return@Column

        Text("Combustible principal", style = MaterialTheme.typography.bodyLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup()
        ) {
            Vehiculo.COMBUSTIBLES_BASE_GLP.forEach { c ->
                ChipCombustible(
                    texto = c.etiqueta,
                    seleccionado = vehiculo.combustibleBase == c,
                    sobreMapa = false,
                    seguirAlMarcarse = false,
                    onClick = { if (vehiculo.combustibleBase != c) onChange(vehiculo.conCombustibleBase(c)) }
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
                titulo = "Gasóleo que sustituye el GLP",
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
            "Autonomía con GLP: unos ${vehiculo.autonomiaGlpKm.roundToInt()} km " +
                "(el depósito se llena al 80 %). " +
                if (vehiculo.esDualFuelDiesel) {
                    "En modo mixto gasta unos ${formatearDecimal(vehiculo.baseEnModoGlpL100, 1)} L de gasóleo " +
                        "y ${formatearDecimal(vehiculo.glpL100, 1)} L de GLP cada 100 km (1 L de gasóleo " +
                        "equivale a unos 1,4 L de GLP). Si apuntas repostajes, se usará tu consumo real."
                } else {
                    "El consumo con gasolina es el de arriba."
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            // TalkBack anuncia "Depósito, 50 L" en vez de un porcentaje.
            modifier = Modifier.semantics { stateDescription = valor; contentDescription = titulo }
        )
    }
}
