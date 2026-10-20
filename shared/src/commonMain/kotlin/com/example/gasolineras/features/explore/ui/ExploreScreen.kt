package com.example.gasolineras.features.explore.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.rememberBottomSheet3AnchorsState

/**
 * Detail of a station inside the sheet: (station id, back, open another station, station unavailable, modifier). Explore
 * does not know the detail feature; the navigation root supplies this.
 */
typealias StationDetailSlot = @Composable (
    stationId: String,
    onBack: () -> Unit,
    onStationClick: (String) -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier
) -> Unit

enum class Tool(val title: String) {
    ROUTE("Gasolineras en mi ruta"),
    LPG("¿Me conviene el GLP?"),
    REFUELS("Mis repostajes"),
    FAVORITES("Favoritas y alertas")
}

/** Where the Explore screen sends the user: another tool, the settings or the profile editor. */
internal class ExploreNavigation(
    val onTool: (Tool) -> Unit,
    val onGarage: () -> Unit,
    val onRouteMode: () -> Unit,
    val onFavorites: () -> Unit,
    val onOpenSettings: () -> Unit,
    /** null = new profile. */
    val onEditProfile: (id: String?) -> Unit
)

/**
 * The map with the stations, the search header and the sheet with the list or the detail.
 *
 * @param onStationClick only used in two-pane mode ([detailInSheet] = false): opens the detail in the right pane.
 * @param detailInSheet true (mobile): the detail opens inside the sheet; false: it is delegated to [onStationClick].
 */
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    detail: StationDetailSlot,
    onStationClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    detailInSheet: Boolean = true,
    onTool: (Tool) -> Unit = {},
    onGarage: () -> Unit = { onTool(Tool.REFUELS) },
    onRouteMode: () -> Unit = { onTool(Tool.ROUTE) },
    onFavorites: () -> Unit = { onTool(Tool.FAVORITES) },
    onEditProfile: (id: String?) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val screen = rememberExploreScreenState(state.resetCount)
    val sheetState = rememberBottomSheet3AnchorsState(
        initialValue = SheetAnchor.HALF,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
    )
    val actions = rememberExploreActions(
        state = state,
        screen = screen,
        sheetState = sheetState,
        detailInSheet = detailInSheet,
        onStationClick = onStationClick,
        onEvent = viewModel::onEvent,
        stateFlow = viewModel.uiState
    )
    val areaLoadVisible by exploreEffects(state, screen, actions)
    ExploreScreenContent(
        state = state,
        screen = screen,
        sheetState = sheetState,
        actions = actions,
        areaLoadVisible = areaLoadVisible,
        detail = detail,
        navigation = ExploreNavigation(onTool, onGarage, onRouteMode, onFavorites, onOpenSettings, onEditProfile),
        modifier = modifier
    )
}
