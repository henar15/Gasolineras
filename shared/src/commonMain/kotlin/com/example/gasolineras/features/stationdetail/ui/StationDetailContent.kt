package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.platform.BannerAd
import com.example.gasolineras.core.utils.readableSchedule
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.station_generic_name
import org.jetbrains.compose.resources.stringResource

/** What [readableSchedule] returns for "L-D: 24H". */
internal const val SCHEDULE_24H = "Abierto 24 h"

/**
 * Complete detail of a station. Extracted for reuse both in [DetailScreen] and in the interactive map BottomSheet or
 * tablet panes. It only paints [state]; every change goes out as an event.
 */
@Composable
fun StationDetailContent(
    state: StationDetailUiState,
    onEvent: (StationDetailEvent) -> Unit,
    onStationClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    showBackAction: Boolean = onBack != null,
    onShareCopy: () -> Unit = {}
) {
    val station = state.station ?: return
    val density = LocalDensity.current
    var barHeight by remember { mutableStateOf(0.dp) }
    val name = station.brandLabel.ifBlank { stringResource(Res.string.station_generic_name) }
    // Without the trailing comma the Ministry sometimes sends ("CALLE JOSE PAULETE,").
    val address = station.address.trim().trimEnd(',').trim().titleFormat()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = barHeight + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Order by usefulness: what is looked for when opening the detail (price, is it worth it?, the other
            // fuels) before the evolution and the day-by-day analysis.
            Header(
                station = station,
                name = name,
                address = address,
                distance = state.distanceKm,
                fuel = state.fuel,
                comparison = state.comparison,
                onClose = onBack.takeIf { showBackAction }
            )
            ComparisonLine(
                station = station,
                c = state.comparison,
                average = state.averages[state.fuel],
                fuel = state.fuel,
                fillLiters = state.fillLiters,
                onStationClick = onStationClick
            )
            PriceTable(
                station = station,
                selectedItem = state.fuel,
                averages = state.averages,
                onSelection = { onEvent(StationDetailEvent.FuelSelected(it)) }
            )
            PriceTrend(state.trend, state.fuel, onRetry = { onEvent(StationDetailEvent.TrendRetried) })
            BestDay(
                state = state.bestDay, fuel = state.fuel,
                onShow = { onEvent(StationDetailEvent.BestDayShown) },
                onRetry = { onEvent(StationDetailEvent.BestDayRetried) }
            )
            ReferenceInfo(station, state.date)
            BannerAd()
        }

        ActionBar(
            station = station,
            name = name,
            address = address,
            fuel = state.fuel, isFavorite = state.isFavorite,
            onFavorite = { onEvent(StationDetailEvent.FavoriteToggled) },
            onShareCopy = onShareCopy,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { barHeight = with(density) { it.height.toDp() } }
        )
    }
}
