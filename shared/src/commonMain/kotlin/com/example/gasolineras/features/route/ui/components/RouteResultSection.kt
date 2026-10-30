package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.PriceBands
import com.example.gasolineras.core.platform.MapPoint
import com.example.gasolineras.core.platform.StationsMap
import com.example.gasolineras.core.domain.priceLevel
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.features.route.ui.RouteUiState

/** Rows before the stations in the list: the summary and the range section. */
private const val HEADER_ITEMS = 2

private const val MAP_HEIGHT_SHARE = 0.42f

/** Decimals of the price shown on the map pill. */
private const val PRICE_DECIMALS = 3

/** The route on a map above the list of its stations; tapping a point on the map takes to its row. */
@Composable
fun RouteResultSection(
    state: RouteUiState,
    route: ComputedRoute,
    position: GeoCoordinate?,
    onStationClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    showMap: Boolean = true
) {
    val bands = state.priceBands
    var selection by rememberSaveable(route) { mutableStateOf<String?>(null) }
    val points = remember(state.stations, bands) { mapPoints(state.stations, bands) }
    val listState = rememberLazyListState()
    LaunchedEffect(selection) {
        val index = state.stations.indexOfFirst { it.station.id == selection }
        if (index >= 0) listState.animateScrollToItem(index + HEADER_ITEMS)
    }
    BoxWithConstraints(modifier.fillMaxSize().padding(top = 8.dp)) {
        val mapHeight = maxHeight * MAP_HEIGHT_SHARE
        Column {
            if (showMap) {
                StationsMap(
                    points = points,
                    user = position?.let { it.lat to it.lon },
                    route = route.points,
                    selectedItem = selection,
                    onPointClick = { selection = it },
                    framingKey = route,
                    modifier = Modifier.fillMaxWidth().height(mapHeight)
                )
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.background(MaterialTheme.colorScheme.surface).navigationBarsPadding()
            ) {
                item {
                    RouteSummary(
                        route = route,
                        fuel = state.fuel,
                        stationCount = state.stations.size,
                        detourKm = state.detourKm,
                        cheapest = state.bestStop,
                        onStationClick = onStationClick
                    )
                }
                item { state.range?.let { RangeSection(report = it, totalKm = route.km) } }
                items(state.stations, key = { it.station.id }) { item ->
                    RouteRow(
                        item = item,
                        fuel = state.fuel,
                        level = priceLevel(item.price, bands.cheap, bands.expensive),
                        selected = item.station.id == selection,
                        onClick = { onStationClick(item.station.id) }
                    )
                }
            }
        }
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
