package com.example.gasolineras.ui.glp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Repostaje
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.util.ComparativaBifuel
import com.example.gasolineras.domain.util.CombustibleBifuel
import com.example.gasolineras.domain.util.OpcionRepostaje
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.compararBifuel
import com.example.gasolineras.domain.util.consumoReal
import com.example.gasolineras.domain.util.mejorOpcion
import com.example.gasolineras.ui.componentes.PantallaHerramienta
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.list.EstadoUbicacion
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Diferencias menores (euros cada 100 km) se consideran empate. */
private const val EMPATE_EUROS_100 = 0.10

@Composable
fun GlpScreen(
    viewModel: GlpViewModel,
    ubicacion: EstadoUbicacion,
    vehiculo: Vehiculo,
    repostajes: List<Repostaje>,
    onPedirUbicacion: () -> Unit,
    onEditarCoche: () -> Unit,
    onActivarBifuel: () -> Unit,
    onPlanificarRuta: () -> Unit,
    onGasolineraClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val posicion = (ubicacion as? EstadoUbicacion.Disponible)?.let { PuntoGeo(it.latitud, it.longitud) }
    LaunchedEffect(posicion, vehiculo.combustibleBase) { viewModel.configurar(posicion, vehiculo.combustibleBase) }

    PantallaHerramienta(titulo = "¿GLP o ${vehiculo.combustibleBase.nombreCorto}?", onBack = onBack) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!vehiculo.bifuelGlp) {
                Aviso(
                    titulo = "Configura tu coche con GLP",
                    texto = "Para comparar necesito saber si es gasolina bifuel o diésel dual-fuel, cuánto " +
                        "gasta con cada combustible y el tamaño del depósito de GLP."
                ) {
                    Button(onClick = onActivarBifuel) { Text("Configurar coche con GLP") }
                }
                return@Column
            }
            if (posicion == null) {
                Aviso(
                    titulo = "Necesito tu ubicación",
                    texto = "La comparativa usa las gasolineras de ${vehiculo.combustibleBase.nombreCorto} y de GLP que tienes cerca."
                ) {
                    Button(onClick = onPedirUbicacion) { Text("Activar ubicación") }
                }
                return@Column
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Buscar a menos de", style = MaterialTheme.typography.labelLarge)
                RADIOS_GLP_KM.forEach { km ->
                    FilterChip(
                        selected = state.radioKm == km,
                        onClick = { viewModel.onRadio(km) },
                        label = { Text("$km km") },
                        shape = CircleShape
                    )
                }
            }

            val error = state.error
            when {
                state.cargando && state.glp.isEmpty() && state.principal.isEmpty() ->
                    LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(64.dp))
                error != null -> Aviso("No se pudieron descargar los precios", error) {
                    Button(onClick = viewModel::cargar) { Text("Reintentar") }
                }
                else -> Comparativa(
                    state = state,
                    vehiculo = vehiculo,
                    repostajes = repostajes,
                    onEditarCoche = onEditarCoche,
                    onPlanificarRuta = onPlanificarRuta,
                    onGasolineraClick = onGasolineraClick
                )
            }
        }
    }
}

@Composable
private fun Comparativa(
    state: GlpUiState,
    vehiculo: Vehiculo,
    repostajes: List<Repostaje>,
    onEditarCoche: () -> Unit,
    onPlanificarRuta: () -> Unit,
    onGasolineraClick: (String) -> Unit
) {
    val base = vehiculo.combustibleBase
    val nombre = base.nombreCorto
    val dual = vehiculo.esDualFuelDiesel
    val realBase = consumoReal(repostajes, base)
    val realGlp = consumoReal(repostajes, Combustible.GLP)
    var usarReal by rememberSaveable { mutableStateOf(true) }
    val real = usarReal && (realBase != null || realGlp != null)
    val consumoBase: Double
    val consumoGlp: Double
    val baseEnModoGlp: Double
    if (dual) {
        // En un dual-fuel se circula en modo mixto: el gasoleo y el GLP de los repostajes son los del
        // modo mixto. El consumo solo con gasoleo (sin GLP) sale de Ajustes.
        consumoBase = vehiculo.consumoL100
        consumoGlp = realGlp?.takeIf { usarReal }?.l100 ?: vehiculo.glpL100
        baseEnModoGlp = realBase?.takeIf { usarReal }?.l100 ?: vehiculo.baseEnModoGlpL100
    } else {
        consumoBase = realBase?.takeIf { usarReal }?.l100 ?: vehiculo.consumoL100
        consumoGlp = realGlp?.takeIf { usarReal }?.l100 ?: vehiculo.glpL100
        baseEnModoGlp = 0.0
    }

    val litrosGlp = vehiculo.litrosDepositoGlp * Vehiculo.LLENADO_UTIL_GLP
    val mejorBase = mejorOpcion(state.principal, vehiculo.litrosDeposito.toDouble(), consumoBase)
    val mejorGlp = mejorOpcion(state.glp, litrosGlp, consumoGlp)

    if (mejorBase == null || mejorGlp == null) {
        Aviso(
            titulo = if (mejorGlp == null) "No hay GLP a menos de ${state.radioKm} km" else "No hay $nombre cerca",
            texto = "Prueba con un radio mayor. Hoy, sin una gasolinera de GLP a mano, toca $nombre."
        ) {}
        return
    }

    var km by rememberSaveable { mutableFloatStateOf(100f) }
    val autonomiaGlp = litrosGlp / consumoGlp * 100.0
    val c = compararBifuel(
        precioPrincipal = mejorBase.precio,
        consumoPrincipal = consumoBase,
        distanciaPrincipalKm = mejorBase.distanciaKm ?: 0.0,
        autonomiaPrincipalKm = vehiculo.litrosDeposito / consumoBase * 100.0,
        precioGlp = mejorGlp.precio,
        consumoGlp = consumoGlp,
        distanciaGlpKm = mejorGlp.distanciaKm ?: 0.0,
        autonomiaGlpKm = autonomiaGlp,
        kmTrayecto = km.toDouble(),
        consumoPrincipalEnModoGlp = baseEnModoGlp
    )

    Veredicto(
        c,
        nombrePrincipal = nombre.replaceFirstChar { it.uppercase() },
        nombreGlp = if (dual) "Modo mixto (GLP)" else "GLP"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TarjetaCombustible(
            titulo = "Solo ${base.etiqueta}",
            mejor = mejorBase,
            cercana = state.principal.firstOrNull(),
            coste100 = c.costePrincipal100,
            consumo = "${formatearDecimal(consumoBase, 1)} L/100",
            gana = c.conviene == CombustibleBifuel.PRINCIPAL && abs(c.ahorro100) >= EMPATE_EUROS_100,
            onGasolineraClick = onGasolineraClick,
            modifier = Modifier.weight(1f)
        )
        TarjetaCombustible(
            titulo = if (dual) "Mixto GLP + diésel" else "GLP",
            mejor = mejorGlp,
            cercana = state.glp.firstOrNull(),
            coste100 = c.costeGlp100,
            consumo = if (dual) {
                "${formatearDecimal(consumoGlp, 1)} L GLP + ${formatearDecimal(baseEnModoGlp, 1)} L gasóleo"
            } else {
                "${formatearDecimal(consumoGlp, 1)} L/100"
            },
            gana = c.conviene == CombustibleBifuel.GLP && abs(c.ahorro100) >= EMPATE_EUROS_100,
            onGasolineraClick = onGasolineraClick,
            modifier = Modifier.weight(1f)
        )
    }

    // Trayecto de X km.
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Un trayecto de",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Text("${km.roundToInt()} km", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            }
            Slider(
                value = km,
                onValueChange = { km = (it / 10).roundToInt() * 10f },
                valueRange = 10f..1000f,
                modifier = Modifier.semantics {
                    contentDescription = "Kilómetros del trayecto"
                    stateDescription = "${km.roundToInt()} km"
                }
            )
            FilaCoste("Solo con $nombre", c.costeTrayectoPrincipal)
            FilaCoste(if (dual) "En modo mixto (GLP)" else "Con GLP", c.costeTrayectoGlp)
            Text(
                when {
                    abs(c.ahorroTrayecto) < 0.05 -> "Prácticamente lo mismo."
                    c.ahorroTrayecto > 0 -> "Con GLP ahorras ${euros(c.ahorroTrayecto)}."
                    else -> "Solo con $nombre ahorras ${euros(-c.ahorroTrayecto)}."
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
            if (km > autonomiaGlp * 0.9) {
                val paradas = ceil(km / (autonomiaGlp * 0.9)).toInt() - 1
                Text(
                    "Tu GLP da para unos ${autonomiaGlp.roundToInt()} km: en este viaje tendrás que repostar GLP " +
                        "${if (paradas <= 1) "una vez" else "$paradas veces"} por el camino, y en ruta escasea.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(onClick = onPlanificarRuta) { Text("Ver las GLP de mi ruta") }
            }
        }
    }

    // Consumos y precio limite.
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (c.precioGlpLimite > 0) {
                    "El GLP compensa mientras cueste menos de ${formatearPrecio(c.precioGlpLimite)} " +
                        "(con el $nombre a ${formatearPrecio(mejorBase.precio)})."
                } else {
                    "Con estos consumos el modo mixto no ahorra gasóleo: revisa los datos del coche."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            val consumoModoGlp = if (dual) {
                "${formatearDecimal(consumoGlp, 1)} L de GLP + ${formatearDecimal(baseEnModoGlp, 1)} L de gasóleo"
            } else {
                "${formatearDecimal(consumoGlp, 1)} L/100 km"
            }
            val origen = if (real) "de tus repostajes" else "de Ajustes"
            Text(
                "Consumos ($origen): ${formatearDecimal(consumoBase, 1)} L/100 km solo con $nombre; " +
                    "en modo GLP, $consumoModoGlp.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (realBase != null || realGlp != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Usar el consumo real de mis repostajes",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = usarReal, onCheckedChange = { usarReal = it })
                }
            }
            TextButton(onClick = onEditarCoche) { Text("Editar datos del coche") }
            Text(
                if (dual) {
                    "En un diésel dual-fuel el GLP se inyecta junto al gasóleo y sustituye solo una parte, " +
                        "así que el modo GLP siempre gasta algo de gasóleo. "
                } else {
                    "Los bifuel arrancan con gasolina y pasan a GLP al calentarse: en trayectos muy cortos gastas " +
                        "algo de gasolina igualmente. "
                } + "El desvío hasta cada gasolinera (ida y vuelta) se reparte entre lo que dura el depósito.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Veredicto(c: ComparativaBifuel, nombrePrincipal: String, nombreGlp: String) {
    val p = LocalColoresPrecio.current
    val empate = abs(c.ahorro100) < EMPATE_EUROS_100
    val (fondo, texto) = if (empate) {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        p.baratoContainer to p.onBaratoContainer
    }
    Surface(color = fondo, contentColor = texto, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Hoy te conviene", style = MaterialTheme.typography.labelLarge)
            Text(
                when {
                    empate -> "Da igual"
                    c.conviene == CombustibleBifuel.GLP -> nombreGlp
                    else -> nombrePrincipal
                },
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                if (empate) {
                    "Cuesta prácticamente lo mismo cada 100 km."
                } else {
                    "Ahorras ${euros(abs(c.ahorro100))} cada 100 km " +
                        "(${(abs(c.ahorroRelativo) * 100).roundToInt()} % menos)."
                },
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun TarjetaCombustible(
    titulo: String,
    mejor: OpcionRepostaje,
    cercana: OpcionRepostaje?,
    coste100: Double,
    consumo: String,
    gana: Boolean,
    onGasolineraClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalColoresPrecio.current
    Surface(
        color = if (gana) p.baratoContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (gana) p.onBaratoContainer else MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(euros(coste100), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Text("cada 100 km", style = MaterialTheme.typography.labelSmall)
            Text(
                "${formatearPrecio(mejor.precio)} · $consumo",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Mejor opción: ${mejor.gasolinera.rotulo.ifBlank { "Gasolinera" }}" +
                    (mejor.distanciaKm?.let { " a ${formatearDistancia(it)}" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onGasolineraClick(mejor.gasolinera.id) }
            )
            if (cercana != null && cercana.gasolinera.id != mejor.gasolinera.id) {
                Text(
                    "Más cercana: ${cercana.gasolinera.rotulo.ifBlank { "Gasolinera" }}" +
                        (cercana.distanciaKm?.let { " a ${formatearDistancia(it)}" } ?: "") +
                        " (${formatearDecimal(cercana.precio, 3)})",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clickable { onGasolineraClick(cercana.gasolinera.id) }
                )
            }
        }
    }
}

@Composable
private fun FilaCoste(etiqueta: String, euros: Double) {
    Row {
        Text(etiqueta, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(euros(euros), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Aviso(titulo: String, texto: String, acciones: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(texto, style = MaterialTheme.typography.bodyMedium)
            acciones()
        }
    }
}

private fun euros(valor: Double): String = formatearDecimal(valor, 2) + " €"
