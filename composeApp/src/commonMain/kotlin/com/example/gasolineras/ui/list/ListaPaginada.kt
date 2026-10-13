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
import com.example.gasolineras.ui.componentes.nivelPrecio

/** Cuantas gasolineras se muestran de golpe y cuantas se anaden cada vez. */
const val TAMANO_PAGINA = 20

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
    onGasolineraClick: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    key(claveReinicio) {
        val listState = rememberLazyListState()
        var visibles by rememberSaveable { mutableStateOf(TAMANO_PAGINA) }
        val mostrados = remember(resultados, visibles) { resultados.take(visibles) }
        val hayMas = mostrados.size < resultados.size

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
            items(mostrados, key = { it.gasolinera.id }) { item ->
                GasolineraCard(
                    item = item,
                    nivel = nivelPrecio(item.precio, precioBarato, precioCaro),
                    onClick = { onGasolineraClick(item.gasolinera.id) },
                    // Reordenar (p. ej. al llegar la ubicacion fresca) se ve como movimiento, no como salto.
                    modifier = Modifier.animateItem()
                )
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
