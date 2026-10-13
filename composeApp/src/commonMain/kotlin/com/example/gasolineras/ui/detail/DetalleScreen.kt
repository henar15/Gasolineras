@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.gasolineras.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.domain.util.distanciaKm
import com.example.gasolineras.platform.MapaGasolinera
import com.example.gasolineras.platform.rememberNavegador
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearDiferencia
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.list.EstadoUbicacion
import com.example.gasolineras.ui.list.GasolinerasViewModel

@Composable
fun DetalleScreen(
    viewModel: GasolinerasViewModel,
    gasolineraId: String,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val gasolinera = remember(gasolineraId, state.fecha) { viewModel.gasolineraPorId(gasolineraId) }
    val abrirNavegacion = rememberNavegador()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = gasolinera?.rotulo?.ifBlank { "Gasolinera" } ?: "Detalle",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = { TextButton(onClick = onBack) { Text("\u2190 Atr\u00e1s") } }
            )
        }
    ) { padding ->
        if (gasolinera == null) {
            Box(Modifier.padding(padding).fillMaxSize(), Alignment.Center) {
                Text("Gasolinera no encontrada")
            }
        } else {
            val lat = gasolinera.latitud
            val lon = gasolinera.longitud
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
            val precioSeleccionado = gasolinera.precios[combustible]

            Column(Modifier.padding(padding).fillMaxSize()) {
                if (lat != null && lon != null) {
                    MapaGasolinera(
                        latitud = lat,
                        longitud = lon,
                        titulo = gasolinera.rotulo.ifBlank { "Gasolinera" },
                        modifier = Modifier.fillMaxWidth().height(260.dp)
                    )
                } else {
                    Box(Modifier.fillMaxWidth().height(120.dp), Alignment.Center) {
                        Text("Esta estaci\u00f3n no tiene coordenadas en el servicio del Ministerio.")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = gasolinera.rotulo.ifBlank { "Gasolinera" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(gasolinera.direccion, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${gasolinera.codigoPostal} ${gasolinera.localidad}, ${gasolinera.provincia}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Horario: ${gasolinera.horario.ifBlank { "no indicado" }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (distancia != null) {
                            Text(
                                "A ${formatearDistancia(distancia)} de ti (en l\u00ednea recta)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (lat != null && lon != null) {
                        Button(
                            onClick = { abrirNavegacion(lat, lon, gasolinera.rotulo) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("C\u00f3mo llegar")
                        }
                    }

                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Precios",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            gasolinera.precios.entries.sortedBy { it.key.ordinal }.forEach { (tipo, precio) ->
                                val destacado = tipo == combustible
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        tipo.etiqueta,
                                        fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        formatearPrecio(precio),
                                        fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
                                        color = if (destacado) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (precioSeleccionado != null && media != null) {
                        val diferencia = precioSeleccionado - media.media
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Comparaci\u00f3n con ${gasolinera.provincia}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Media de ${combustible.etiqueta}: ${formatearPrecio(media.media)} " +
                                        "(${media.muestras} estaciones)"
                                )
                                Text(
                                    text = if (diferencia < 0) {
                                        "Esta gasolinera est\u00e1 ${formatearDecimal(-diferencia, 3)} \u20ac/L por debajo de la media"
                                    } else {
                                        "Esta gasolinera est\u00e1 ${formatearDecimal(diferencia, 3)} \u20ac/L por encima de la media"
                                    },
                                    color = if (diferencia < 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    "Diferencia: ${formatearDiferencia(diferencia)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
