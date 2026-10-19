package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.platform.SingleStationMap
import com.example.gasolineras.core.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.core.theme.LocalSharedTransitionScope
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.explore.ui.ExploreViewModel
import com.example.gasolineras.features.explore.ui.LocationState
import com.example.gasolineras.features.favorites.data.FavoritesRepository
import com.example.gasolineras.features.stationdetail.data.HistoryRepository

/** Alto del mapa: el 40 % de la pantalla, entre 160 y 300 dp (en horizontal no se come la ficha). */
private val MIN_MAP_HEIGHT = 160.dp
private val MAX_MAP_HEIGHT = 300.dp

/** Lo que la hoja de contenido se monta sobre el mapa. */
private val OVERLAP = 28.dp

/**
 * Orden pensado para la decision: (1) esta abierta y a cuanto queda, (2) compensa frente a las de
 * alrededor, (3) como ha evolucionado, (4) el resto de combustibles, (5) informacion de referencia.
 *
 * @param onBack null en el modo de dos paneles (no hay a donde volver).
 * @param onGasolineraClick abre otra ficha (enlace a "la mas barata cerca").
 */
@Composable
fun DetailScreen(
    viewModel: ExploreViewModel,
    history: HistoryRepository,
    stationId: String,
    favorites: FavoritesRepository,
    onBack: (() -> Unit)?,
    onStationClick: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val station = remember(stationId, state.date) { viewModel.stationById(stationId) }
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalNavAnimatedVisibilityScope.current
    val motion = MaterialTheme.motionScheme
    @OptIn(ExperimentalSharedTransitionApi::class)
    val sharedDetailModifier = if (sharedScope != null && animScope != null) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "card-$stationId"),
                animatedVisibilityScope = animScope,
                boundsTransform = { _, _ -> motion.fastSpatialSpec() }
            )
        }
    } else {
        Modifier
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .then(sharedDetailModifier)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val mapHeight = (maxHeight * 0.4f).coerceIn(MIN_MAP_HEIGHT, MAX_MAP_HEIGHT)
        if (station == null) {
            Text("Gasolinera no encontrada", Modifier.align(Alignment.Center))
        } else {
            val lat = station.latitude
            val lon = station.longitude
            val name = station.brandLabel.ifBlank { "Gasolinera" }
            val position = state.location as? LocationState.Available
            val address = station.address.titleFormat()

            // Mapa fijo detras: hacer scroll sobre el no debe pelear con el paneo del mapa.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(mapHeight)
                    // El mapa es una vista nativa: sin recorte pinta fuera de su panel (dos paneles).
                    .clipToBounds()
                    .semantics { contentDescription = "Mapa: $name en $address" }
            ) {
                if (lat != null && lon != null) {
                    SingleStationMap(
                        latitude = lat,
                        longitude = lon,
                        title = name,
                        user = position?.let { it.latitude to it.longitude },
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
                    .padding(top = mapHeight - OVERLAP)
            ) {
                StationDetailContent(
                    station = station,
                    state = state,
                    history = history,
                    favorites = favorites,
                    onBack = onBack,
                    onStationClick = onStationClick,
                    provinceAverage = viewModel::provinceAverage,
                    modifier = Modifier.fillMaxSize(),
                    showBackAction = false
                )
            }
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                }
            }
        }
    }
}
