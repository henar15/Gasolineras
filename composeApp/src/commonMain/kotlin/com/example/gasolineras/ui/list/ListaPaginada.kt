package com.example.gasolineras.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.platform.AnuncioNativo
import com.example.gasolineras.platform.anunciosDisponibles
import com.example.gasolineras.ui.componentes.nivelPrecio
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Cuantas gasolineras se muestran de golpe y cuantas se anaden cada vez. */
const val TAMANO_PAGINA = 20

/** Posicion del primer anuncio nativo y separacion entre los siguientes. */
private const val PRIMER_ANUNCIO = 5
private const val CADA_ANUNCIO = 15

/** Se pide la siguiente pagina cuando faltan este numero de elementos o menos para el final. */
private const val UMBRAL_CARGA = 3

/**
 * Muestra los resultados de [TAMANO_PAGINA] en [TAMANO_PAGINA]: al acercarse al final de lo
 * mostrado se anaden otros 20. Los datos ya estan en memoria (el servicio del Ministerio
 * devuelve todo de una vez), asi que es paginacion de visualizacion.
 *
 * Cuando cambia [claveReinicio] (filtros, orden o ubicacion) la lista vuelve arriba y a la
 * primera pagina. Al volver desde el detalle se conservan la posicion y las paginas cargadas.
 */
@Composable
fun ListaPaginada(
    resultados: List<ItemGasolinera>,
    claveReinicio: Any,
    precioBarato: Double?,
    precioCaro: Double?,
    mediasProvinciales: Map<String, MediaProvincial> = emptyMap(),
    minutoActual: LocalDateTime = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) },
    litrosDeposito: Int,
    onGasolineraClick: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    key(claveReinicio) {
        val listState = rememberLazyListState()
        var visibles by rememberSaveable { mutableStateOf(TAMANO_PAGINA) }
        val mostrados = remember(resultados, visibles) { resultados.take(visibles) }
        val hayMas = mostrados.size < resultados.size
        // Sin anuncios (sin consentimiento, iOS...) no se reservan huecos: quedaria un espacio vacio.
        val conAnuncios = anunciosDisponibles()

        LaunchedEffect(listState, mostrados.size, hayMas) {
            if (!hayMas) return@LaunchedEffect
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                .collect { ultimoVisible ->
                    if (ultimoVisible >= mostrados.size - UMBRAL_CARGA) {
                        visibles += TAMANO_PAGINA
                    }
                }
        }

        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Bloques de gasolineras con un anuncio nativo entre medias (tras la 5.a y luego cada 15).
            var desde = 0
            var hueco = 0
            while (desde < mostrados.size) {
                val hasta = minOf(if (hueco == 0) PRIMER_ANUNCIO else desde + CADA_ANUNCIO, mostrados.size)
                items(mostrados.subList(desde, hasta), key = { it.gasolinera.id }) { item ->
                    GasolineraCard(
                        item = item,
                        nivel = nivelPrecio(item.precio, precioBarato, precioCaro),
                        mediaProvincial = mediasProvinciales[item.gasolinera.idProvincia],
                        minutoActual = minutoActual,
                        litrosDeposito = litrosDeposito,
                        onClick = { onGasolineraClick(item.gasolinera.id) },
                        // Reordenar (p. ej. al llegar la ubicacion fresca) se ve como movimiento, no como salto.
                        modifier = Modifier.animateItem()
                    )
                }
                if (conAnuncios && hasta - desde == (if (hueco == 0) PRIMER_ANUNCIO else CADA_ANUNCIO)) {
                    val esteHueco = hueco
                    item(key = "anuncio-$esteHueco", contentType = "anuncio") {
                        AnuncioNativo(hueco = esteHueco, modifier = Modifier.animateItem())
                    }
                }
                desde = hasta
                hueco++
            }
            if (hayMas) {
                item(key = "cargando-mas") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator()
                    }
                }
            }
        }
    }
}
