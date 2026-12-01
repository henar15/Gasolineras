package com.example.gasolineras.features.explore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.Zone
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.platform.NativeAdSlot
import com.example.gasolineras.core.platform.adsAvailable
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.features.explore.domain.PriceGroup
import com.example.gasolineras.features.explore.domain.RowLabels
import com.example.gasolineras.features.explore.ui.components.StationCard
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.price_group_header
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

/** How many stations are shown at once and how many are added each time. */
const val PAGE_SIZE = 20

/** The next page is requested when this number of items or fewer remain until the end. */
private const val LOAD_THRESHOLD = 3

/** Space between the rows of a segment: small, so that the rounded corners read as one block. */
private val SEGMENT_GAP = 2.dp

/**
 * Shows the results [PAGE_SIZE] at a time: when nearing the end of what is shown another 20 are added. The data is
 * already in memory (the Ministry service returns everything at once), so this is display pagination.
 *
 * Layout and pages are decided over all the results ([listEntries]) and the page only cuts them, so a tie group
 * header always counts all its stations. Native ads go between groups, never inside one, and do not animate.
 * [selectedId] is the row marked by a bar that slides when it changes (two panes).
 *
 * When [resetKey] changes (filters, order or location) the list goes back to the top and to the first page. When
 * returning from the detail the position and the loaded pages are kept.
 */
@Composable
fun PagedList(
    results: List<StationItem>,
    fuel: FuelType,
    resetKey: Any,
    zone: Zone,
    priceGroups: List<PriceGroup>,
    /** Which position labels the rows write, from the order shown ([rowLabelsFor]). */
    labels: RowLabels,
    selectedId: String?,
    currentMinute: LocalDateTime = LocalClock.current.localNow(),
    tankLiters: Int,
    onStationClick: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    key(resetKey) {
        val listState = rememberLazyListState()
        var visibleOnes by rememberSaveable { mutableStateOf(PAGE_SIZE) }
        // Without ads (no consent, iOS...) no slots are reserved: an empty space would remain.
        val withAds = adsAvailable()
        val entries = remember(results.size, priceGroups, withAds) {
            val ads = if (withAds) nativeAdPositions(priceGroups, results.size) else emptyList()
            listEntries(results.size, priceGroups, ads)
        }
        val shown = remember(entries, visibleOnes) { visibleEntries(entries, visibleOnes) }
        val hasMore = visibleOnes < results.size

        LoadMoreEffect(listState, shown.size, hasMore) { visibleOnes += PAGE_SIZE }

        Box(modifier) {
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(SEGMENT_GAP)
            ) {
                items(shown, key = { entryKey(it, results) }, contentType = { it::class }) { entry ->
                    when (entry) {
                        is ListEntry.Header -> GroupHeader(entry.group, fuel)
                        is ListEntry.Ad -> NativeAdSlot(
                            gap = entry.gap,
                            modifier = Modifier.padding(vertical = Spacing.item)
                        )
                        is ListEntry.Row -> {
                            val item = results[entry.index]
                            StationCard(
                                item = item,
                                fuel = fuel,
                                word = zone.positionOf(item.price)?.word,
                                labels = labels,
                                currentMinute = currentMinute,
                                tankLiters = tankLiters,
                                selected = item.station.id == selectedId,
                                segmentIndex = entry.segmentIndex,
                                segmentCount = entry.segmentCount,
                                onClick = { onStationClick(item.station.id) },
                                // Reordering (e.g. when the fresh location arrives) is seen as movement, not a jump.
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
                if (hasMore) {
                    item(key = "cargando-mas") {
                        Box(Modifier.fillMaxWidth().padding(Spacing.item), contentAlignment = Alignment.Center) {
                            LoadingIndicator()
                        }
                    }
                }
            }
            SelectionMark(
                listState = listState,
                selectedKey = selectedId,
                startPadding = contentPadding.calculateStartPadding(LocalLayoutDirection.current)
            )
        }
    }
}

/** Asks for the next page when the last visible entry is within [LOAD_THRESHOLD] of the end of what is shown. */
@Composable
private fun LoadMoreEffect(listState: LazyListState, shownCount: Int, hasMore: Boolean, onLoadMore: () -> Unit) {
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, shownCount, hasMore) {
        if (!hasMore) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { lastVisible -> if (lastVisible >= shownCount - LOAD_THRESHOLD) loadMore() }
    }
}

/** Keys are stable ids: a station's, the first station of a group (never its price: two runs can tie at one price). */
private fun entryKey(entry: ListEntry, results: List<StationItem>): String = when (entry) {
    is ListEntry.Header -> "grupo-${results[entry.group.from].station.id}"
    is ListEntry.Ad -> "anuncio-${entry.gap}"
    is ListEntry.Row -> results[entry.index].station.id
}

@Composable
private fun GroupHeader(group: PriceGroup, fuel: FuelType) {
    val price = "${formatDecimal(group.price, 3)} ${fuel.priceUnit.symbol}"
    Text(
        stringResource(Res.string.price_group_header, price, group.size),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.screen, top = Spacing.group, bottom = Spacing.tight)
            .semantics { heading() }
    )
}
