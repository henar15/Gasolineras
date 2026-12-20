package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.PriceBands
import com.example.gasolineras.core.domain.priceLevel
import com.example.gasolineras.core.platform.MapPoint
import com.example.gasolineras.core.platform.StationsMap
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.features.route.ui.RouteUiState
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_stretches_title
import org.jetbrains.compose.resources.stringResource

/** Where a screen hands its map over to be drawn in another pane; null takes it back. */
typealias MapSlot = ((@Composable (Modifier) -> Unit)?) -> Unit

/** Rows before the stretches in the list: the summary, the best stop, the range section and the title. */
private const val HEADER_ITEMS = 4

private const val MAP_HEIGHT_SHARE = 0.42f

/** Decimals of the price shown on the map pill. */
private const val PRICE_DECIMALS = 3

/**
 * The route on a map above the list of its stations; tapping a point on the map takes to its row. With [mapElsewhere]
 * (two panes) the map is not drawn here: it is handed over to be drawn in the other pane, and taken back on leaving.
 */
@Composable
fun RouteResultSection(
    state: RouteUiState,
    route: ComputedRoute,
    position: GeoCoordinate?,
    onStationClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    showMap: Boolean = true,
    mapElsewhere: MapSlot? = null
) {
    val bands = state.priceBands
    val selectionState = rememberSaveable(route) { mutableStateOf<String?>(null) }
    val selection by selectionState
    val points = remember(state.stations, bands) { mapPoints(state.stations, bands) }
    val map: @Composable (Modifier) -> Unit = remember(points, route, position) {
        { mapModifier ->
            StationsMap(
                points = points,
                user = position?.let { it.lat to it.lon },
                route = route.points,
                selectedItem = selectionState.value,
                onPointClick = { selectionState.value = it },
                framingKey = route,
                modifier = mapModifier
            )
        }
    }
    if (showMap && mapElsewhere != null) {
        DisposableEffect(mapElsewhere) { onDispose { mapElsewhere(null) } }
        SideEffect { mapElsewhere(map) }
    }
    val entries = remember(state.stretches) { routeListEntries(state.stretches) }
    val currentMinute = rememberCurrentMinute()
    val listState = rememberLazyListState()
    LaunchedEffect(selection) {
        val id = selection ?: return@LaunchedEffect
        val index = entries.indexOfFirst { it.key == stopKey(id) }
        if (index >= 0) listState.animateScrollToItem(index + HEADER_ITEMS)
    }
    BoxWithConstraints(modifier.fillMaxSize().padding(top = Spacing.item)) {
        val mapHeight = maxHeight * MAP_HEIGHT_SHARE
        Column {
            if (showMap && mapElsewhere == null) map(Modifier.fillMaxWidth().height(mapHeight))
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(Spacing.screen),
                // No gap between lines: the strip of the stretches runs on without breaks.
                modifier = Modifier.background(MaterialTheme.colorScheme.surface).navigationBarsPadding()
            ) {
                routeHeaderItems(state, route, onStationClick)
                routeStretchItems(entries, state.fuel, selection, currentMinute, onStationClick)
            }
        }
    }
}

/** The [HEADER_ITEMS] lines before the stretches: summary, best stop, range and the title of the stretches. */
private fun LazyListScope.routeHeaderItems(
    state: RouteUiState,
    route: ComputedRoute,
    onStationClick: (String) -> Unit
) {
        item {
            RouteSummary(
                route = route,
                fuel = state.fuel,
                stationCount = state.stations.size,
                detourKm = state.detourKm
            )
        }
        item {
            state.bestStop?.let { stop ->
                BestStopCard(
                    stop = stop,
                    fuel = state.fuel,
                    onClick = { onStationClick(stop.station.id) },
                    modifier = Modifier.padding(top = Spacing.group)
                )
            }
        }
        item {
            state.range?.let {
                RangeSection(report = it, totalKm = route.km, modifier = Modifier.padding(top = Spacing.group))
            }
        }
        item {
            Text(
                stringResource(Res.string.route_stretches_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.block)
            )
        }
}

private fun mapPoints(stations: List<RouteStation>, bands: PriceBands): List<MapPoint> = stations.mapNotNull { item ->
    val lat = item.station.latitude ?: return@mapNotNull null
    val lon = item.station.longitude ?: return@mapNotNull null
    MapPoint(
        id = item.station.id,
        lat = lat,
        lon = lon,
        label = formatDecimal(item.price, PRICE_DECIMALS),
        level = priceLevel(item.price, bands.cheap, bands.expensive),
        brand = item.station.brand,
        price = item.price
    )
}
