package com.example.gasolineras.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.lerp
import com.example.gasolineras.ui.componentes.LocalSheetAnimatedScope
import com.example.gasolineras.ui.componentes.LogoMarca
import com.example.gasolineras.ui.componentes.elementoCompartido
import com.example.gasolineras.ui.componentes.limitesCompartidos
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import com.example.gasolineras.data.local.FavoritasRepositorio
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.data.repository.PuntoPrecio
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.distanciaKm
import com.example.gasolineras.domain.util.estadoApertura
import com.example.gasolineras.platform.AnuncioBanner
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
import com.example.gasolineras.ui.list.ItemGasolinera
import com.example.gasolineras.ui.list.MediaProvincial
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock

private const val TOLERANCIA = 0.005

/** Lo que devuelve [horarioLegible] para "L-D: 24H". */
private const val HORARIO_24H = "Abierto 24 h"

/**
 * Ficha completa de detalle de una gasolinera.
 * Extraida para reutilizacion tanto en [DetalleScreen] como en el BottomSheet del mapa interactivo o paneles tablet.
 */
@Composable
fun ContenidoDetalleGasolinera(
    gasolinera: Gasolinera,
    state: GasolinerasUiState,
    historico: HistoricoRepository,
    favoritas: FavoritasRepositorio,
    onBack: (() -> Unit)? = null,
    onGasolineraClick: (String) -> Unit,
    mediaProvincia: ((provincia: String, combustible: Combustible) -> MediaProvincial?)? = null,
    modifier: Modifier = Modifier,
    mostrarAccionVolver: Boolean = onBack != null
) {
    val density = LocalDensity.current
    var altoBarra by remember { mutableStateOf(0.dp) }

    val lat = gasolinera.latitud
    val lon = gasolinera.longitud
    val nombre = gasolinera.rotulo.ifBlank { "Gasolinera" }
    // Sin la coma final que trae a veces el Ministerio ("CALLE JOSE PAULETE,").
    val direccion = gasolinera.direccion.trim().trimEnd(',').trim().formatoTitulo()
    val posicion = state.ubicacion as? EstadoUbicacion.Disponible
    val distancia = if (posicion != null && lat != null && lon != null) {
        distanciaKm(posicion.latitud, posicion.longitud, lat, lon)
    } else {
        null
    }

    var combustible by remember(gasolinera.id) {
        mutableStateOf(
            state.filtros.combustible.takeIf { it in gasolinera.precios }
                ?: gasolinera.precios.keys.minByOrNull { it.ordinal }
                ?: state.filtros.combustible
        )
    }

    val medias = remember(gasolinera.id, state.fecha, state.mediasProvinciales, state.filtros.combustible, mediaProvincia) {
        gasolinera.precios.keys.associateWith { provCombustible ->
            mediaProvincia?.invoke(gasolinera.provincia, provCombustible)
                ?: if (provCombustible == state.filtros.combustible) {
                    state.mediasProvinciales[gasolinera.idProvincia]?.takeIf { it.muestras >= 3 }
                } else {
                    null
                }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = altoBarra + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val comparacion = rememberComparacion(gasolinera, combustible, medias[combustible], state)
            // Orden por utilidad: lo que se busca al abrir la ficha (precio, ¿compensa?, los demás
            // combustibles) antes que la evolución y el análisis por días.
            Cabecera(
                gasolinera = gasolinera,
                nombre = nombre,
                direccion = direccion,
                distancia = distancia,
                combustible = combustible,
                comparacion = comparacion,
                onCerrar = onBack.takeIf { mostrarAccionVolver }
            )
            LineaComparacion(
                gasolinera = gasolinera,
                c = comparacion,
                media = medias[combustible],
                litrosDeposito = state.filtros.vehiculo.litrosDeposito,
                onGasolineraClick = onGasolineraClick
            )
            TablaPrecios(
                gasolinera = gasolinera,
                seleccionado = combustible,
                medias = medias,
                onSeleccion = { combustible = it }
            )
            Evolucion(gasolinera, combustible, historico)
            MejorDia(gasolinera, combustible, historico)
            InfoReferencia(gasolinera, state.fecha)
            AnuncioBanner()
        }

        val listaFavoritas by favoritas.items.collectAsStateWithLifecycle()
        BarraAcciones(
            gasolinera = gasolinera,
            nombre = nombre,
            direccion = direccion,
            combustible = combustible,
            esFavorita = listaFavoritas.any { it.id == gasolinera.id },
            onFavorita = { favoritas.alternar(gasolinera, combustible) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { altoBarra = with(density) { it.height.toDp() } }
        )

    }
}

// ------------------------------------------------------------------ cabecera

/**
 * Logo, nombre y dirección arriba (con la X a la derecha en el sheet, como Google Maps); debajo los
 * chips y la tarjeta de precio. En el sheet es el destino del container transform de la tarjeta.
 */
@Composable
private fun Cabecera(
    gasolinera: Gasolinera,
    nombre: String,
    direccion: String,
    distancia: Double?,
    combustible: Combustible,
    comparacion: Comparacion,
    onCerrar: (() -> Unit)?
) {
    val ambito = LocalSheetAnimatedScope.current
    val localidad = gasolinera.localidad.formatoTitulo()
    val lugar = listOf(gasolinera.codigoPostal.trim(), localidad).filter { it.isNotBlank() }.joinToString(" ")
    val lineaDireccion = listOf(direccion, lugar).filter { it.isNotBlank() }.joinToString(" · ")
    val apertura = remember(gasolinera.id) {
        estadoApertura(gasolinera.horario, Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()))
    }

    Column(
        // Solo en el sheet: en DetalleScreen la pantalla entera ya es el destino de "card-id".
        modifier = Modifier
            .fillMaxWidth()
            .limitesCompartidos("card-${gasolinera.id}", ambito, MaterialTheme.shapes.medium),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LogoMarca(
                rotulo = gasolinera.rotulo,
                size = 44.dp,
                modifier = Modifier.elementoCompartido("logo-${gasolinera.id}", ambito)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    nombre,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (lineaDireccion.isNotBlank()) {
                    Text(
                        lineaDireccion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onCerrar != null) {
                // Se come el margen del botón: la X queda alineada con el borde y con el nombre.
                IconButton(onClick = onCerrar, modifier = Modifier.offset(x = 8.dp, y = (-4).dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar ficha")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                apertura?.let { ChipApertura(it) }
                distancia?.let { Chip(formatearDistancia(it), Icons.Filled.Place) }
                when (gasolinera.margen) {
                    "D" -> Chip("Margen derecho")
                    "I" -> Chip("Margen izquierdo")
                }
            }
            TarjetaPrecio(
                combustible,
                comparacion,
                Modifier
                    .widthIn(min = 120.dp, max = 168.dp)
                    .limitesCompartidos("precio-${gasolinera.id}", ambito, MaterialTheme.shapes.large)
            )
        }
    }
}

@Composable
private fun ChipApertura(estado: EstadoApertura) {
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
            Text(texto, style = MaterialTheme.typography.labelMedium)
        }
    }
}

// --------------------------------------------------------------- comparacion

private class Comparacion(
    val precio: Double?,
    val nivel: NivelPrecio,
    val puesto: Int?,
    val total: Int,
    val masBarata: ItemGasolinera?
)

@Composable
private fun rememberComparacion(
    gasolinera: Gasolinera,
    combustible: Combustible,
    media: MediaProvincial?,
    state: GasolinerasUiState
): Comparacion = remember(gasolinera.id, combustible, media, state.resultados, state.filtros.combustible) {
    val precio = gasolinera.precios[combustible]
    val alrededor = if (combustible != state.filtros.combustible) {
        emptyList()
    } else {
        state.resultados.sortedBy { it.precio }.takeIf { l -> l.any { it.gasolinera.id == gasolinera.id } }.orEmpty()
    }
    val puesto = alrededor.indexOfFirst { it.gasolinera.id == gasolinera.id }.takeIf { it >= 0 }?.plus(1)
    val nivel = when {
        precio == null -> NivelPrecio.NORMAL
        puesto != null && alrededor.size >= 4 -> when {
            puesto <= (alrededor.size + 3) / 4 -> NivelPrecio.BARATO
            puesto > alrededor.size * 3 / 4 -> NivelPrecio.CARO
            else -> NivelPrecio.NORMAL
        }
        media != null && abs(precio - media.media) >= TOLERANCIA ->
            if (precio < media.media) NivelPrecio.BARATO else NivelPrecio.CARO
        else -> NivelPrecio.NORMAL
    }
    Comparacion(precio, nivel, puesto, alrededor.size, alrededor.firstOrNull())
}

@Composable
private fun TarjetaPrecio(combustible: Combustible, c: Comparacion, modifier: Modifier = Modifier) {
    val (fondo, texto) = coloresNivel(c.nivel)
    Surface(color = fondo, contentColor = texto, shape = MaterialTheme.shapes.large, modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(combustible.etiqueta, style = MaterialTheme.typography.labelMedium, maxLines = 2)
            if (c.precio == null) {
                Text("No disponible", style = MaterialTheme.typography.titleSmall)
                return@Column
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    formatearDecimal(c.precio, 3),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                Text(" €/L", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 4.dp))
            }
            c.puesto?.let { puesto ->
                Text(
                    if (puesto == 1) "La más barata de ${c.total}" else "${puesto}ª de ${c.total} en tu zona",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LineaComparacion(
    gasolinera: Gasolinera,
    c: Comparacion,
    media: MediaProvincial?,
    litrosDeposito: Int,
    onGasolineraClick: (String) -> Unit
) {
    val precio = c.precio ?: return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val masBarata = c.masBarata
        if (masBarata != null && masBarata.gasolinera.id != gasolinera.id) {
            val dif = precio - masBarata.precio
            val nombre = masBarata.gasolinera.rotulo.ifBlank { "Otra" }
            val donde = masBarata.distanciaKm?.let { " a ${formatearDistancia(it)}" }.orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$nombre$donde cuesta ${formatearDecimal(dif, 3)} €/L menos " +
                        "(${formatearDecimal(dif * litrosDeposito, 2)} € en $litrosDeposito L)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onGasolineraClick(masBarata.gasolinera.id) }) { Text("Ver") }
            }
        }
        if (media != null) {
            val dif = precio - media.media
            val provincia = gasolinera.provincia.formatoTitulo()
            val p = LocalColoresPrecio.current
            val (texto, color) = when {
                abs(dif) < TOLERANCIA -> "En la media de $provincia" to MaterialTheme.colorScheme.onSurface
                dif < 0 -> "${formatearDecimal(-dif, 2)} € menos que la media de $provincia" to p.barato
                else -> "${formatearDecimal(dif, 2)} € más que la media de $provincia" to p.caro
            }
            Text(texto, style = MaterialTheme.typography.labelLarge, color = color)
            Text(
                "Media ${formatearPrecio(media.media)} · ${media.muestras} estaciones",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                    "Últimos 30 días",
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
                        "No se pudo cargar el histórico.",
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
                            "El Ministerio no tiene histórico de este combustible aquí.",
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
        dif < 0 -> Chip("${formatearDecimal(-dif, 3)} €", Icons.Filled.KeyboardArrowDown, p.baratoContainer, p.onBaratoContainer)
        else -> Chip("${formatearDecimal(dif, 3)} €", Icons.Filled.KeyboardArrowUp, p.caroContainer, p.onCaroContainer)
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
    // "Abierto 24 h" ya lo dice el chip de la cabecera. Comparación exacta (L-D:24H): un horario
    // con algún tramo de 24 h sigue teniendo detalle que mostrar.
    val horario = horarioLegible(gasolinera.horario)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (horario != HORARIO_24H) {
            Text("Horario", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(horario, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            "Datos del Ministerio para la Transición Ecológica · $fecha",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// --------------------------------------------------------- barra inferior

@Composable
private fun BarraAcciones(
    gasolinera: Gasolinera,
    nombre: String,
    direccion: String,
    combustible: Combustible,
    esFavorita: Boolean,
    onFavorita: () -> Unit,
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
                Text("Cómo llegar", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(
                onClick = {
                    val precio = gasolinera.precios[combustible]?.let { " · ${combustible.etiqueta}: ${formatearPrecio(it)}" }.orEmpty()
                    val mapa = if (lat != null && lon != null) "\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lon" else ""
                    compartir("$nombre$precio\n$direccion, ${gasolinera.localidad.formatoTitulo()}$mapa")
                },
                modifier = Modifier.size(56.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Compartir")
            }
            BotonFavorita(
                esFavorita = esFavorita,
                onCambio = { nuevo ->
                    haptica.alternar(nuevo)
                    onFavorita()
                }
            )
        }
    }
}

/**
 * Favorita con morph, mismo patrón que ChipCombustible (y por lo mismo sin ToggleButton de M3: su
 * forma no rebota, el color salta y se anuncia como casilla). Círculo → cuadrado redondeado con
 * spring expressive; color con effects; el corazón cruza y crece de 0,8 a 1. Todo depende solo de
 * [esFavorita]: con "Quitar animaciones" salta al estado final.
 */
@Composable
private fun BotonFavorita(esFavorita: Boolean, onCambio: (Boolean) -> Unit) {
    val expressive = remember { MotionScheme.expressive() }
    val esquema = MaterialTheme.colorScheme
    val progreso by animateFloatAsState(if (esFavorita) 1f else 0f, expressive.fastSpatialSpec())
    // En dp y no en %: por encima del 50 % el radio se recorta y el rebote no se vería.
    val forma = RoundedCornerShape(lerp(ALTO_BOTON / 2, 16.dp, progreso).coerceAtLeast(0.dp))
    val fondo by animateColorAsState(
        if (esFavorita) esquema.primaryContainer else esquema.surfaceContainerHighest,
        expressive.fastEffectsSpec()
    )
    val contenido by animateColorAsState(
        if (esFavorita) esquema.onPrimaryContainer else esquema.onSurfaceVariant,
        expressive.fastEffectsSpec()
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(ALTO_BOTON)
            .clip(forma)
            .background(fondo)
            // La descripción en el mismo nodo que el toggle: un solo elemento para TalkBack.
            .semantics {
                contentDescription = "Favorita"
                stateDescription = if (esFavorita) "En favoritas" else "No está en favoritas"
            }
            .toggleable(value = esFavorita, role = Role.Switch, onValueChange = onCambio)
    ) {
        AnimatedContent(
            targetState = esFavorita,
            transitionSpec = {
                (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.8f)) togetherWith
                    fadeOut(expressive.fastEffectsSpec())
            },
            contentAlignment = Alignment.Center
        ) { marcada ->
            Icon(
                if (marcada) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = null,
                tint = contenido
            )
        }
    }
}

private val ALTO_BOTON = 56.dp
