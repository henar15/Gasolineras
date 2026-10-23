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
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.domain.priceLevel
import com.example.gasolineras.core.utils.localNow
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.features.explore.ui.components.StationCard

/** How many stations are shown at once and how many are added each time. */
const val PAGE_SIZE = 20

/** Position of the first native ad and spacing between the following ones. */
private const val FIRST_AD_POSITION = 5
private const val AD_INTERVAL = 15

/** The next page is requested when this number of items or fewer remain until the end. */
private const val LOAD_THRESHOLD = 3

/**
 * Shows the results [PAGE_SIZE] at a time: when nearing the end of what is shown another 20 are added. The data is
 * already in memory (the Ministry service returns everything at once), so this is display pagination.
 *
 * When [resetKey] changes (filters, order or location) the list goes back to the top and to the first page. When
 * returning from the detail the position and the loaded pages are kept.
 */
@Composable
fun PagedList(
    results: List<StationItem>,
    fuel: FuelType,
    resetKey: Any,
    cheapPrice: Double?,
    expensivePrice: Double?,
    currentMinute: LocalDateTime = LocalClock.current.localNow(),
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
        // Without ads (no consent, iOS...) no slots are reserved: an empty space would remain.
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
            // Blocks of stations with a native ad in between (after the 5th and then every 15).
            var from = 0
            var gap = 0
            while (from < shown.size) {
                val until = minOf(if (gap == 0) FIRST_AD_POSITION else from + AD_INTERVAL, shown.size)
                items(shown.subList(from, until), key = { it.station.id }) { item ->
                    StationCard(
                        item = item,
                        fuel = fuel,
                        level = priceLevel(item.price, cheapPrice, expensivePrice),
                        currentMinute = currentMinute,
                        tankLiters = tankLiters,
                        onClick = { onStationClick(item.station.id) },
                        // Reordering (e.g. when the fresh location arrives) is seen as movement, not as a jump.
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
