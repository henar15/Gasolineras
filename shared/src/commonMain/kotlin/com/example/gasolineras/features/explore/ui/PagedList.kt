package com.example.gasolineras.features.explore.ui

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
import com.example.gasolineras.core.platform.NativeAdSlot
import com.example.gasolineras.core.platform.adsAvailable
import com.example.gasolineras.core.ui.components.priceLevel
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Cuantas gasolineras se muestran de golpe y cuantas se anaden cada vez. */
const val PAGE_SIZE = 20

/** Posicion del primer anuncio nativo y separacion entre los siguientes. */
private const val FIRST_AD_POSITION = 5
private const val AD_INTERVAL = 15

/** Se pide la siguiente pagina cuando faltan este numero de elementos o menos para el final. */
private const val LOAD_THRESHOLD = 3

/**
 * Muestra los resultados de [TAMANO_PAGINA] en [TAMANO_PAGINA]: al acercarse al final de lo
 * mostrado se anaden otros 20. Los datos ya estan en memoria (el servicio del Ministerio
 * devuelve todo de una vez), asi que es paginacion de visualizacion.
 *
 * Cuando cambia [claveReinicio] (filtros, orden o ubicacion) la lista vuelve arriba y a la
 * primera pagina. Al volver desde el detalle se conservan la posicion y las paginas cargadas.
 */
@Composable
fun PagedList(
    results: List<StationItem>,
    resetKey: Any,
    cheapPrice: Double?,
    expensivePrice: Double?,
    currentMinute: LocalDateTime = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) },
    tankLiters: Int,
    onStationClick: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    key(resetKey) {
        val listState = rememberLazyListState()
        var visibleOnes by rememberSaveable { mutableStateOf(PAGE_SIZE) }
        val shown = remember(results, visibleOnes) { results.take(visibleOnes) }
        val hasMore = shown.size < results.size
        // Sin anuncios (sin consentimiento, iOS...) no se reservan huecos: quedaria un espacio vacio.
        val withAds = adsAvailable()

        LaunchedEffect(listState, shown.size, hasMore) {
            if (!hasMore) return@LaunchedEffect
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                .collect { lastVisible ->
                    if (lastVisible >= shown.size - LOAD_THRESHOLD) {
                        visibleOnes += PAGE_SIZE
                    }
                }
        }

        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Bloques de gasolineras con un anuncio nativo entre medias (tras la 5.a y luego cada 15).
            var from = 0
            var gap = 0
            while (from < shown.size) {
                val until = minOf(if (gap == 0) FIRST_AD_POSITION else from + AD_INTERVAL, shown.size)
                items(shown.subList(from, until), key = { it.station.id }) { item ->
                    StationCard(
                        item = item,
                        level = priceLevel(item.price, cheapPrice, expensivePrice),
                        currentMinute = currentMinute,
                        tankLiters = tankLiters,
                        onClick = { onStationClick(item.station.id) },
                        // Reordenar (p. ej. al llegar la ubicacion fresca) se ve como movimiento, no como salto.
                        modifier = Modifier.animateItem()
                    )
                }
                if (withAds && until - from == (if (gap == 0) FIRST_AD_POSITION else AD_INTERVAL)) {
                    val thisGap = gap
                    item(key = "anuncio-$thisGap", contentType = "anuncio") {
                        NativeAdSlot(gap = thisGap, modifier = Modifier.animateItem())
                    }
                }
                from = until
                gap++
            }
            if (hasMore) {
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
