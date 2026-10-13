package com.example.gasolineras.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.data.repository.PuntoPrecio
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.distanciaKm
import com.example.gasolineras.domain.util.estadoApertura
import com.example.gasolineras.platform.MapaGasolinera
import com.example.gasolineras.platform.rememberCompartir
import com.example.gasolineras.platform.rememberNavegador
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.componentes.coloresNivel
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.format.formatoTitulo
import com.example.gasolineras.ui.format.horarioLegible
import com.example.gasolineras.ui.format.textoApertura
import com.example.gasolineras.ui.list.EstadoUbicacion
import com.example.gasolineras.ui.list.GasolinerasUiState
import com.example.gasolineras.ui.list.GasolinerasViewModel
import com.example.gasolineras.ui.list.MediaProvincial
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import com.example.gasolineras.ui.theme.coloresProvincia
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock

/** Alto del mapa: el 40 % de la pantalla, entre 160 y 300 dp (en horizontal no se come la ficha). */
private val ALTO_MAPA_MIN = 160.dp
private val ALTO_MAPA_MAX = 300.dp

/** Lo que la hoja de contenido se monta sobre el mapa. */
private val SOLAPE = 28.dp

/** Diferencias menores que esto respecto a una referencia se consideran "igual". */
private const val TOLERANCIA = 0.005

/**
 * Orden pensado para la decision: (1) esta abierta y a cuanto queda, (2) compensa frente a las de
 * alrededor, (3) como ha evolucionado, (4) el resto de combustibles, (5) informacion de referencia.
 *
 * @param onBack null en el modo de dos paneles (no hay a donde volver).
 * @param onGasolineraClick abre otra ficha (enlace a "la mas barata cerca").
 */
@Composable
fun DetalleScreen(
    viewModel: GasolinerasViewModel,
    historico: HistoricoRepository,
    gasolineraId: String,
    onBack: (() -> Unit)?,
    onGasolineraClick: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val gasolinera = remember(gasolineraId, state.fecha) { viewModel.gasolineraPorId(gasolineraId) }
    val density = LocalDensity.current
    var altoBarra by remember { mutableStateOf(0.dp) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val altoMapa = (maxHeight * 0.4f).coerceIn(ALTO_MAPA_MIN, ALTO_MAPA_MAX)
        if (gasolinera == null) {
            Text("Gasolinera no encontrada", Modifier.align(Alignment.Center))
        } else {
            val lat = gasolinera.latitud
            val lon = gasolinera.longitud
            val nombre = gasolinera.rotulo.ifBlank { "Gasolinera" }
            val posicion = state.ubicacion as? EstadoUbicacion.Disponible
            val distancia = if (posicion != null && lat != null && lon != null) {
                distanciaKm(posicion.latitud, posicion.longitud, lat, lon)
            } else {
                null
            }
            // Combustible destacado en esta ficha: empieza siendo el del filtro (si lo vende) y
            // cambia al tocar otra fila de la tabla, sin tocar el filtro de la lista.
            var combustible by remember(gasolineraId) {
                mutableStateOf(
                    state.filtros.combustible.takeIf { it in gasolinera.precios }
                        ?: gasolinera.precios.keys.minByOrNull { it.ordinal }
                        ?: state.filtros.combustible
                )
            }
            val medias = remember(gasolinera.id, state.fecha) {
                gasolinera.precios.keys.associateWith { viewModel.mediaProvincia(gasolinera.provincia, it) }
            }

            // Mapa fijo detras: hacer scroll sobre el no debe pelear con el paneo del mapa.
            val direccion = gasolinera.direccion.formatoTitulo()
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(altoMapa)
                    // El mapa es una vista nativa: sin recorte pinta fuera de su panel (dos paneles).
                    .clipToBounds()
                    .semantics { contentDescription = "Mapa: $nombre en $direccion" }
            ) {
                if (lat != null && lon != null) {
                    MapaGasolinera(
                        latitud = lat,
                        longitud = lon,
                        titulo = nombre,
                        usuario = posicion?.let { it.latitud to it.longitud },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Sin coordenadas en el servicio del Ministerio",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = altoMapa - SOLAPE)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        // La barra inferior es fija: el contenido termina por encima de ella.
                        .padding(top = 24.dp, bottom = altoBarra + 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Cabecera(gasolinera, nombre, direccion, distancia)
                    Comparacion(
                        gasolinera = gasolinera,
                        combustible = combustible,
                        media = medias[combustible],
                        state = state,
                        onGasolineraClick = onGasolineraClick
                    )
                    Evolucion(gasolinera, combustible, historico)
                    TablaPrecios(
                        gasolinera = gasolinera,
                        seleccionado = combustible,
                        medias = medias,
                        onSeleccion = { combustible = it }
                    )
                    InfoReferencia(gasolinera, state.fecha)
                }
            }

            BarraAcciones(
                gasolinera = gasolinera,
                nombre = nombre,
                direccion = direccion,
                combustible = combustible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { altoBarra = with(density) { it.height.toDp() } }
            )
        }

        if (onBack != null) {
            // Boton atras flotando sobre el mapa (el mapa es una vista nativa: no admite blur detras).
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(12.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atr\u00e1s")
                }
            }
        }
    }
}

// ------------------------------------------------------------------ cabecera

@Composable
private fun Cabecera(gasolinera: Gasolinera, nombre: String, direccion: String, distancia: Double?) {
    val provincia = gasolinera.provincia.formatoTitulo()
    val localidad = gasolinera.localidad.formatoTitulo()
    val apertura = remember(gasolinera.id) {
        estadoApertura(gasolinera.horario, Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()))
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            nombre,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier.semantics { heading() }
        )
        // Lo que decide si vas: si esta abierta y a cuanto queda.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            apertura?.let { ChipApertura(it) }
            distancia?.let { Chip(formatearDistancia(it), Icons.Filled.Place) }
            when (gasolinera.margen) {
                "D" -> Chip("Margen derecho")
                "I" -> Chip("Margen izquierdo")
            }
        }
        Text(direccion, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Si la localidad es la capital ("Avila" en "Avila") no se repite: basta el chip.
            val cp = if (sinTildes(localidad) == sinTildes(provincia)) {
                gasolinera.codigoPostal
            } else {
                "${gasolinera.codigoPostal} $localidad"
            }
            Text(cp, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            val (fondo, texto) = coloresProvincia(gasolinera.idProvincia)
            Chip(provincia, fondo = fondo, contenido = texto)
        }
    }
}

@Composable
private fun ChipApertura(estado: EstadoApertura) {
    // Verde si esta abierta, rojo si no: el texto lo dice igualmente (no depende del color).
    val p = LocalColoresPrecio.current
    val (fondo, texto) = when (estado) {
        is EstadoApertura.Cerrada -> p.caroContainer to p.onCaroContainer
        else -> p.baratoContainer to p.onBaratoContainer
    }
    Chip(textoApertura(estado), Icons.Filled.DateRange, fondo, texto)
}

@Composable
private fun Chip(
    texto: String,
    icono: ImageVector? = null,
    fondo: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contenido: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(shape = CircleShape, color = fondo, contentColor = contenido) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (icono != null) {
                Icon(icono, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// --------------------------------------------------------------- comparacion

@Composable
private fun Comparacion(
    gasolinera: Gasolinera,
    combustible: Combustible,
    media: MediaProvincial?,
    state: GasolinerasUiState,
    onGasolineraClick: (String) -> Unit
) {
    val precio = gasolinera.precios[combustible]
    // Frente a las de alrededor: los resultados de la lista (mismo radio y filtros). Solo vale si el
    // combustible es el de la lista; si se ha elegido otro en la tabla, se compara con la provincia.
    val alrededor = remember(state.resultados, combustible, gasolinera.id) {
        if (combustible != state.filtros.combustible) null
        else state.resultados.sortedBy { it.precio }.takeIf { lista -> lista.any { it.gasolinera.id == gasolinera.id } }
    }
    val puesto = alrededor?.indexOfFirst { it.gasolinera.id == gasolinera.id }?.plus(1)
    val masBarata = alrededor?.firstOrNull()
    val nivel = when {
        precio == null -> NivelPrecio.NORMAL
        puesto != null && alrededor.size >= 4 ->
            when {
                puesto <= (alrededor.size + 3) / 4 -> NivelPrecio.BARATO
                puesto > alrededor.size * 3 / 4 -> NivelPrecio.CARO
                else -> NivelPrecio.NORMAL
            }
        media != null && abs(precio - media.media) >= TOLERANCIA ->
            if (precio < media.media) NivelPrecio.BARATO else NivelPrecio.CARO
        else -> NivelPrecio.NORMAL
    }
    val (fondo, texto) = coloresNivel(nivel)

    Surface(color = fondo, contentColor = texto, shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(combustible.etiqueta, style = MaterialTheme.typography.labelLarge)
            if (precio == null) {
                Text("No disponible en esta estaci\u00f3n", style = MaterialTheme.typography.titleMedium)
                return@Column
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(formatearDecimal(precio, 3), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
                Text(" \u20ac/L", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            }

            if (puesto != null && alrededor != null) {
                Text(
                    if (puesto == 1) "La m\u00e1s barata de ${alrededor.size} en tu zona"
                    else "La ${puesto}\u00aa m\u00e1s barata de ${alrededor.size} en tu zona",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (masBarata != null && masBarata.gasolinera.id != gasolinera.id) {
                    val dif = precio - masBarata.precio
                    val litros = state.filtros.vehiculo.litrosDeposito
                    val donde = masBarata.distanciaKm?.let { " a ${formatearDistancia(it)}" }.orEmpty()
                    Text(
                        "${masBarata.gasolinera.rotulo.ifBlank { "Otra" }}$donde cuesta ${formatearDecimal(dif, 3)} \u20ac/L " +
                            "menos (${formatearDecimal(dif * litros, 2)} \u20ac en $litros L).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(
                        onClick = { onGasolineraClick(masBarata.gasolinera.id) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Ver ${masBarata.gasolinera.rotulo.ifBlank { "la m\u00e1s barata" }}", color = texto, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // La media provincial queda como dato secundario.
            if (media != null) {
                val dif = precio - media.media
                Text(
                    when {
                        abs(dif) < TOLERANCIA -> "En la media de ${gasolinera.provincia.formatoTitulo()}"
                        dif < 0 -> "${formatearDecimal(-dif, 3)} \u20ac/L por debajo de la media de ${gasolinera.provincia.formatoTitulo()}"
                        else -> "${formatearDecimal(dif, 3)} \u20ac/L por encima de la media de ${gasolinera.provincia.formatoTitulo()}"
                    } + " (${formatearPrecio(media.media)}, ${media.muestras} estaciones)",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

// ----------------------------------------------------------------- evolucion

private sealed interface EstadoHistorico {
    data object Cargando : EstadoHistorico
    data object Error : EstadoHistorico
    data class Datos(val puntos: List<PuntoPrecio>) : EstadoHistorico
}

@Composable
private fun Evolucion(gasolinera: Gasolinera, combustible: Combustible, historico: HistoricoRepository) {
    var estado by remember(gasolinera.id, combustible) { mutableStateOf<EstadoHistorico>(EstadoHistorico.Cargando) }
    var reintentos by remember { mutableIntStateOf(0) }
    LaunchedEffect(gasolinera.id, combustible, reintentos) {
        estado = EstadoHistorico.Cargando
        val hoy = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        estado = runCatching { historico.historico(gasolinera, combustible, hoy) }.fold(
            onSuccess = { puntos ->
                // El ultimo punto es el precio de hoy, que ya tenemos.
                val actual = gasolinera.precios[combustible]?.let { PuntoPrecio(hoy, it) }
                EstadoHistorico.Datos(puntos + listOfNotNull(actual))
            },
            onFailure = { EstadoHistorico.Error }
        )
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "\u00daltimos 30 d\u00edas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                (estado as? EstadoHistorico.Datos)?.puntos?.takeIf { it.size >= 2 }?.let { TendenciaChip(it) }
            }
            when (val e = estado) {
                EstadoHistorico.Cargando -> Box(Modifier.fillMaxWidth().height(140.dp), Alignment.Center) {
                    LoadingIndicator()
                }
                EstadoHistorico.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "No se pudo cargar el hist\u00f3rico.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { reintentos++ }) { Text("Reintentar") }
                }
                is EstadoHistorico.Datos ->
                    if (e.puntos.size >= 2) {
                        GraficaPrecio(e.puntos)
                    } else {
                        Text(
                            "El Ministerio no tiene hist\u00f3rico de este combustible aqu\u00ed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
            }
        }
    }
}

@Composable
private fun TendenciaChip(puntos: List<PuntoPrecio>) {
    val dif = puntos.last().precio - puntos.first().precio
    val p = LocalColoresPrecio.current
    when {
        abs(dif) < TOLERANCIA -> Chip("Estable")
        dif < 0 -> Chip("${formatearDecimal(-dif, 3)} \u20ac", Icons.Filled.KeyboardArrowDown, p.baratoContainer, p.onBaratoContainer)
        else -> Chip("${formatearDecimal(dif, 3)} \u20ac", Icons.Filled.KeyboardArrowUp, p.caroContainer, p.onCaroContainer)
    }
}

// ------------------------------------------------------------ tabla precios

@Composable
private fun TablaPrecios(
    gasolinera: Gasolinera,
    seleccionado: Combustible,
    medias: Map<Combustible, MediaProvincial?>,
    onSeleccion: (Combustible) -> Unit
) {
    val haptica = rememberHaptica()
    val p = LocalColoresPrecio.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                "Todos los precios",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() }
            )
            Text(
                "Toca uno para verlo arriba. Flechas: respecto a la media de la provincia.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            val filas = gasolinera.precios.entries.sortedBy { it.key.ordinal }
            filas.forEachIndexed { i, (tipo, precio) ->
                val destacado = tipo == seleccionado
                val media = medias[tipo]?.media
                val flecha = when {
                    media == null || abs(precio - media) < TOLERANCIA -> null
                    precio < media -> Icons.Filled.KeyboardArrowDown to p.barato
                    else -> Icons.Filled.KeyboardArrowUp to p.caro
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (destacado) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .clickable(role = Role.RadioButton) {
                            if (!destacado) haptica.seleccion()
                            onSeleccion(tipo)
                        }
                        .semantics { selected = destacado }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tipo.etiqueta,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    flecha?.let { (icono, color) ->
                        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        formatearPrecio(precio),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (destacado) FontWeight.Bold else FontWeight.Medium
                    )
                }
                if (i < filas.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------- referencia

@Composable
private fun InfoReferencia(gasolinera: Gasolinera, fecha: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Horario", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(horarioLegible(gasolinera.horario), style = MaterialTheme.typography.bodyMedium)
        Text(
            "Datos del Ministerio para la Transici\u00f3n Ecol\u00f3gica \u00b7 $fecha",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// --------------------------------------------------------- barra inferior

/** Fija abajo para que nunca tape contenido (el FAB anterior tapaba la tabla y la fuente). */
@Composable
private fun BarraAcciones(
    gasolinera: Gasolinera,
    nombre: String,
    direccion: String,
    combustible: Combustible,
    modifier: Modifier = Modifier
) {
    val abrirNavegacion = rememberNavegador()
    val compartir = rememberCompartir()
    val haptica = rememberHaptica()
    val lat = gasolinera.latitud
    val lon = gasolinera.longitud
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 8.dp, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    haptica.confirmar()
                    if (lat != null && lon != null) abrirNavegacion(lat, lon, nombre)
                },
                enabled = lat != null && lon != null,
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Icon(Iconos.Directions, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("C\u00f3mo llegar", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(
                onClick = {
                    val precio = gasolinera.precios[combustible]?.let { " \u00b7 ${combustible.etiqueta}: ${formatearPrecio(it)}" }.orEmpty()
                    val mapa = if (lat != null && lon != null) "\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lon" else ""
                    compartir("$nombre$precio\n$direccion, ${gasolinera.localidad.formatoTitulo()}$mapa")
                },
                modifier = Modifier.height(56.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Compartir")
            }
        }
    }
}

private fun sinTildes(s: String): String = s.lowercase()
    .replace('\u00e1', 'a').replace('\u00e9', 'e').replace('\u00ed', 'i').replace('\u00f3', 'o').replace('\u00fa', 'u')
