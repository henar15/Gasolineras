package com.example.gasolineras.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumExtendedFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.distanciaKm
import com.example.gasolineras.platform.MapaGasolinera
import com.example.gasolineras.platform.rememberNavegador
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.componentes.coloresNivel
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.format.formatoTitulo
import com.example.gasolineras.ui.format.horarioLegible
import com.example.gasolineras.ui.list.EstadoUbicacion
import com.example.gasolineras.ui.list.GasolinerasViewModel
import com.example.gasolineras.ui.list.MediaProvincial
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.theme.coloresProvincia
import kotlin.math.abs

private val ALTO_MAPA = 320.dp

/** Lo que la hoja de contenido se monta sobre el mapa. */
private val SOLAPE = 28.dp

/** Diferencias menores que esto respecto a la media se consideran "en la media". */
private const val TOLERANCIA_MEDIA = 0.005

@Composable
fun DetalleScreen(
    viewModel: GasolinerasViewModel,
    gasolineraId: String,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val gasolinera = remember(gasolineraId, state.fecha) { viewModel.gasolineraPorId(gasolineraId) }
    val abrirNavegacion = rememberNavegador()
    val haptica = rememberHaptica()

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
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
            val combustible = state.filtros.combustible
            val media = remember(gasolinera.id, combustible, state.fecha) {
                viewModel.mediaProvincia(gasolinera.provincia, combustible)
            }

            // Mapa fijo detras: hacer scroll sobre el no debe pelear con el paneo del mapa.
            if (lat != null && lon != null) {
                MapaGasolinera(
                    latitud = lat,
                    longitud = lon,
                    titulo = nombre,
                    usuario = posicion?.let { it.latitud to it.longitud },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ALTO_MAPA)
                )
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(ALTO_MAPA)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Sin coordenadas en el servicio del Ministerio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = ALTO_MAPA - SOLAPE)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 24.dp, bottom = 120.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Cabecera(gasolinera, nombre, distancia)
                    PrecioDestacado(gasolinera, combustible, media, state.filtros.vehiculo.litrosDeposito)
                    TablaPrecios(gasolinera, combustible)
                    Text(
                        "Datos del Ministerio para la Transici\u00f3n Ecol\u00f3gica \u00b7 ${state.fecha}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (lat != null && lon != null) {
                MediumExtendedFloatingActionButton(
                    onClick = {
                        haptica.confirmar()
                        abrirNavegacion(lat, lon, nombre)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(20.dp)
                ) {
                    Icon(Iconos.Directions, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text("C\u00f3mo llegar")
                }
            }
        }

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

@Composable
private fun Cabecera(gasolinera: Gasolinera, nombre: String, distancia: Double?) {
    val provincia = gasolinera.provincia.formatoTitulo()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            nombre,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            modifier = Modifier.semantics { heading() }
        )
        Text(gasolinera.direccion.formatoTitulo(), style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${gasolinera.codigoPostal} ${gasolinera.localidad.formatoTitulo()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            val (fondo, texto) = coloresProvincia(gasolinera.idProvincia)
            Surface(shape = CircleShape, color = fondo, contentColor = texto) {
                Text(
                    provincia,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        if (distancia != null) Dato(Icons.Filled.Place, "${formatearDistancia(distancia)} en l\u00ednea recta")
        Dato(Icons.Filled.DateRange, horarioLegible(gasolinera.horario))
    }
}

@Composable
private fun Dato(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PrecioDestacado(
    gasolinera: Gasolinera,
    combustible: Combustible,
    media: MediaProvincial?,
    litrosDeposito: Int
) {
    val precio = gasolinera.precios[combustible]
    val diferencia = if (precio != null && media != null) precio - media.media else null
    val nivel = when {
        diferencia == null || abs(diferencia) < TOLERANCIA_MEDIA -> NivelPrecio.NORMAL
        diferencia < 0 -> NivelPrecio.BARATO
        else -> NivelPrecio.CARO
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
                Text(
                    formatearDecimal(precio, 3),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    " \u20ac/L",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            if (media != null && diferencia != null) {
                Text(
                    text = when (nivel) {
                        NivelPrecio.NORMAL -> "En la media de ${gasolinera.provincia.formatoTitulo()}"
                        NivelPrecio.BARATO ->
                            "${formatearDecimal(-diferencia, 3)} \u20ac/L por debajo de la media de ${gasolinera.provincia.formatoTitulo()}"
                        NivelPrecio.CARO ->
                            "${formatearDecimal(diferencia, 3)} \u20ac/L por encima de la media de ${gasolinera.provincia.formatoTitulo()}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (nivel != NivelPrecio.NORMAL) {
                    val deposito = abs(diferencia) * litrosDeposito
                    Text(
                        (if (nivel == NivelPrecio.BARATO) "Ahorras " else "Pagas ") +
                            "${formatearDecimal(deposito, 2)} \u20ac " +
                            (if (nivel == NivelPrecio.BARATO) "" else "de m\u00e1s ") +
                            "en un dep\u00f3sito de ${litrosDeposito} L",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    "Media: ${formatearPrecio(media.media)} \u00b7 ${media.muestras} estaciones",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun TablaPrecios(gasolinera: Gasolinera, seleccionado: Combustible) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                "Todos los precios",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            val filas = gasolinera.precios.entries.sortedBy { it.key.ordinal }
            filas.forEachIndexed { i, (tipo, precio) ->
                val destacado = tipo == seleccionado
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        tipo.etiqueta,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        formatearPrecio(precio),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (destacado) FontWeight.Bold else FontWeight.Medium,
                        color = if (destacado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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
