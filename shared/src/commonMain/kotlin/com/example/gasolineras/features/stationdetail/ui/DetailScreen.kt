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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.ErrorSnackbarEffect
import com.example.gasolineras.core.platform.SingleStationMap
import com.example.gasolineras.core.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.core.theme.LocalSharedTransitionScope
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_back
import com.example.gasolineras.resources.detail_map_description
import com.example.gasolineras.resources.detail_share_copied
import com.example.gasolineras.resources.detail_no_coordinates
import com.example.gasolineras.resources.detail_not_found
import com.example.gasolineras.resources.station_generic_name
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Map height: 40 % of the screen, between 160 and 300 dp (in landscape it does not eat the detail). */
private val MIN_MAP_HEIGHT = 160.dp
private val MAX_MAP_HEIGHT = 300.dp

/** How much the content sheet overlaps the map. */
private val OVERLAP = 28.dp

/**
 * Order designed for the decision: (1) is it open and how far, (2) is it worth it compared with those around, (3) how
 * it has evolved, (4) the rest of the fuels, (5) reference information.
 *
 * @param onBack null in two-pane mode (there is nowhere to go back to).
 * @param onStationClick opens another detail (link to "the cheapest nearby").
 * @param showMap false on web: no map strip; the detail starts at the top with its own close action.
 */
@Composable
fun DetailScreen(
    viewModel: StationDetailViewModel,
    stationId: String,
    onBack: (() -> Unit)?,
    onStationClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    showMap: Boolean = true
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val station = state.station
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbarEffect(state.error, snackbar) { viewModel.onEvent(StationDetailEvent.ErrorDismissed) }
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(Res.string.detail_share_copied)
    val onShareCopy: () -> Unit = { scope.launch { snackbar.showSnackbar(copiedText) } }
    LaunchedEffect(viewModel, station != null) {
        if (station != null) viewModel.onEvent(StationDetailEvent.ScreenOpened)
    }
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
        modifier
            .fillMaxSize()
            .then(sharedDetailModifier)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val mapHeight = (maxHeight * 0.4f).coerceIn(MIN_MAP_HEIGHT, MAX_MAP_HEIGHT)
        if (station == null) {
            Text(stringResource(Res.string.detail_not_found), Modifier.align(Alignment.Center))
        } else if (!showMap) {
            StationDetailContent(
                state = state,
                onEvent = viewModel::onEvent,
                onStationClick = onStationClick,
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                onBack = onBack,
                showBackAction = onBack != null,
                onShareCopy = onShareCopy
            )
        } else {
            val lat = station.latitude
            val lon = station.longitude
            val name = station.brandLabel.ifBlank { stringResource(Res.string.station_generic_name) }
            val position = state.position
            val address = station.address.titleFormat()
            val mapDescription = stringResource(Res.string.detail_map_description, name, address)

            // Fixed map behind: scrolling over it must not fight with the map pan.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(mapHeight)
                    // The map is a native view: without clipping it paints outside its pane (two panes).
                    .clipToBounds()
                    .semantics { contentDescription = mapDescription }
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
                            stringResource(Res.string.detail_no_coordinates),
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
                    state = state,
                    onEvent = viewModel::onEvent,
                    onStationClick = onStationClick,
                    modifier = Modifier.fillMaxSize(),
                    onBack = onBack,
                    showBackAction = false,
                    onShareCopy = onShareCopy
                )
            }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().aboveNotices())
        if (onBack != null && showMap) {
            // Back button floating over the map (the map is a native view: it does not allow blur behind).
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(Spacing.screen)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back)
                    )
                }
            }
        }
    }
}
