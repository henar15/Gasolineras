package com.example.gasolineras.features.route.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.Haptics
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.FuelChip
import com.example.gasolineras.core.ui.components.FuelRow
import com.example.gasolineras.core.ui.components.PlaceField
import com.example.gasolineras.core.ui.components.PlaceSuggestions
import com.example.gasolineras.features.route.ui.components.RouteComputing
import com.example.gasolineras.features.route.ui.components.RouteError
import com.example.gasolineras.features.route.ui.components.RouteIdle
import com.example.gasolineras.features.route.ui.components.MapSlot
import com.example.gasolineras.features.route.ui.components.RouteResultSection
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_detour_km
import com.example.gasolineras.resources.route_detour_label
import com.example.gasolineras.resources.route_from
import com.example.gasolineras.resources.route_from_choose
import com.example.gasolineras.resources.route_from_location
import com.example.gasolineras.resources.route_title
import com.example.gasolineras.resources.route_to
import com.example.gasolineras.resources.route_to_placeholder
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Gas stations along a route: the origin and destination fields, the fuel and the maximum detour, and the result. */
@Composable
fun RouteScreen(
    viewModel: RouteViewModel,
    onStationClick: (String, FuelType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showMap: Boolean = true,
    /** With two panes, where the map goes instead of above the list. */
    mapElsewhere: MapSlot? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RouteScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        onStationClick = { id -> onStationClick(id, state.fuel) },
        onBack = onBack,
        modifier = modifier,
        showMap = showMap,
        mapElsewhere = mapElsewhere
    )
}

@Composable
internal fun RouteScreenContent(
    state: RouteUiState,
    onEvent: (RouteEvent) -> Unit,
    onStationClick: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showMap: Boolean = true,
    mapElsewhere: MapSlot? = null
) {
    val haptics = rememberHaptics()
    ToolScreen(title = stringResource(Res.string.route_title), onBack = onBack) { padding ->
        Column(modifier.padding(padding).fillMaxSize()) {
            RouteFields(state, onEvent)
            val editing = state.editing
            val searchError = state.searchError
            if (editing != null && searchError != null) {
                RouteError(searchError, onRetry = { onEvent(RouteEvent.SearchRetryClicked) })
            } else if (
                editing != null &&
                (state.suggestions.isNotEmpty() || state.searching || editing == Endpoint.ORIGIN)
            ) {
                PlaceSuggestions(
                    suggestions = state.suggestions,
                    searching = state.searching,
                    offerLocation = editing == Endpoint.ORIGIN && state.userPosition != null,
                    onPick = { onEvent(RouteEvent.PlacePicked(editing, it)) }
                )
            } else {
                Spacer(Modifier.height(Spacing.item))
                RouteOptions(state, onEvent, haptics)
                RouteBody(state, onEvent, onStationClick, showMap, mapElsewhere)
            }
        }
    }
}

@Composable
private fun RouteFields(state: RouteUiState, onEvent: (RouteEvent) -> Unit) {
    val hasLocation = state.userPosition != null
    Column(
        Modifier.padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.item),
        verticalArrangement = Arrangement.spacedBy(Spacing.item)
    ) {
        PlaceField(
            label = stringResource(Res.string.route_from),
            text = state.originText,
            empty = stringResource(if (hasLocation) Res.string.route_from_location else Res.string.route_from_choose),
            onText = { onEvent(RouteEvent.TextChanged(Endpoint.ORIGIN, it)) },
            onFocus = { onEvent(RouteEvent.EditStarted(Endpoint.ORIGIN)) },
            onDelete = { onEvent(RouteEvent.PlacePicked(Endpoint.ORIGIN, null)) },
            // Origin null = leave from the location: said with the icon, not only with text.
            emptyIcon = if (hasLocation && state.origin == null) AppIcons.MyLocation else null
        )
        PlaceField(
            label = stringResource(Res.string.route_to),
            text = state.destinationText,
            empty = stringResource(Res.string.route_to_placeholder),
            onText = { onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, it)) },
            onFocus = { onEvent(RouteEvent.EditStarted(Endpoint.DESTINATION)) },
            onDelete = { onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, "")) }
        )
    }
}

@Composable
private fun RouteOptions(state: RouteUiState, onEvent: (RouteEvent) -> Unit, haptics: Haptics) {
    FuelRow(
        selectedItem = state.fuel,
        onChange = {
            haptics.selection()
            onEvent(RouteEvent.FuelSelected(it))
        },
        overMap = false,
        margin = Spacing.screen
    )
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item)
    ) {
        Text(stringResource(Res.string.route_detour_label), style = MaterialTheme.typography.labelLarge)
        DETOURS_KM.forEach { km ->
            FuelChip(
                text = stringResource(Res.string.route_detour_km, km.roundToInt()),
                selectedItem = state.detourKm == km,
                onClick = {
                    if (state.detourKm != km) {
                        haptics.selection()
                        onEvent(RouteEvent.DetourSelected(km))
                    }
                },
                overMap = false
            )
        }
    }
}

@Composable
private fun RouteBody(
    state: RouteUiState,
    onEvent: (RouteEvent) -> Unit,
    onStationClick: (String) -> Unit,
    showMap: Boolean,
    mapElsewhere: MapSlot?
) {
    val route = state.route
    val error = state.error
    when {
        state.computing -> RouteComputing()
        error != null -> RouteError(error, onRetry = { onEvent(RouteEvent.RetryClicked) })
        route == null -> RouteIdle()
        else -> RouteResultSection(
            state = state,
            route = route,
            position = state.userPosition,
            onStationClick = onStationClick,
            showMap = showMap,
            mapElsewhere = mapElsewhere
        )
    }
}
