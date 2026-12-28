package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.fillLitersFor
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.ConnectedButtons
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.utils.SummaryScope
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.resultsSummary
import com.example.gasolineras.features.explore.domain.PlacePrompt
import com.example.gasolineras.features.explore.domain.showInitialLoad
import com.example.gasolineras.features.explore.domain.rowLabelsFor
import com.example.gasolineras.features.explore.ui.ExploreUiState
import com.example.gasolineras.features.explore.ui.PagedList
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_retry
import com.example.gasolineras.resources.detail_directions
import com.example.gasolineras.resources.sheet_close_selection
import com.example.gasolineras.resources.sheet_enable_location
import com.example.gasolineras.resources.sheet_from_price
import com.example.gasolineras.resources.sheet_load_error
import com.example.gasolineras.resources.sheet_searching
import com.example.gasolineras.resources.sheet_view_detail
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StationsSheetContent(
    state: ExploreUiState,
    selectedId: String?,
    markedId: String?,
    currentMinute: LocalDateTime,
    onViewDetail: (String) -> Unit,
    onDirections: (Double, Double, String) -> Unit,
    onUnmark: () -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onStationClick: (String) -> Unit,
    onViewAll: () -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onNoLocationChip: () -> Unit,
    onCardHeight: (Dp) -> Unit,
    onSummaryHeight: (Dp) -> Unit,
    navInset: Dp
) {
    val texts = LocalFormatTexts.current
    val selectedItem = state.results.firstOrNull { it.station.id == selectedId }
    val density = LocalDensity.current

    if (selectedItem != null) {
        // On leaving composition (deselection or station out of results) the peek goes back to the summary.
        DisposableEffect(Unit) { onDispose { onCardHeight(0.dp) } }
        // Selected Station mode in the Sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // It is measured so the peek grows to the card and its buttons.
                .onSizeChanged { onCardHeight(with(density) { it.height.toDp() }) }
                .padding(horizontal = Spacing.screen, vertical = Spacing.item),
            verticalArrangement = Arrangement.spacedBy(Spacing.item)
        ) {
            StationCard(
                item = selectedItem,
                fuel = state.filters.fuel,
                word = state.zone.positionOf(selectedItem.price)?.word,
                currentMinute = currentMinute,
                tankLiters = state.filters.vehicle.fillLitersFor(state.filters.fuel),
                onClick = { onViewDetail(selectedItem.station.id) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.item),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onViewDetail(selectedItem.station.id) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(Res.string.sheet_view_detail))
                }

                val lat = selectedItem.station.latitude
                val lon = selectedItem.station.longitude
                if (lat != null && lon != null) {
                    FilledTonalButton(
                        onClick = { onDirections(lat, lon, selectedItem.station.brandLabel) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(Res.string.detail_directions))
                    }
                }

                IconButton(onClick = onUnmark) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(Res.string.sheet_close_selection))
                }
            }
        }
    } else {
        // List / General Summary mode
        Column(Modifier.fillMaxSize()) {
            // Sheet header on two lines: area summary and order (connected buttons). Only this header is measured
            // (not the list): with a large font the peek grows until it fits. Its height does not depend on the
            // sheet, so there is no measure → anchors → measure loop.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onSummaryHeight(with(density) { it.height.toDp() }) }
                    .padding(horizontal = Spacing.screen, vertical = Spacing.tight),
                verticalArrangement = Arrangement.spacedBy(Spacing.tight)
            ) {
                if (state.placePicker.prompt == PlacePrompt.CHIP) NoLocationChip(onNoLocationChip)
                val scope = when {
                    // With text the search covers all Spain and has no radius: it is neither "near" nor "in this
                    // area".
                    state.filters.search.isNotBlank() -> SummaryScope.SPAIN
                    state.area != null -> SummaryScope.AREA
                    state.location is LocationState.Available -> SummaryScope.NEAR
                    else -> SummaryScope.SPAIN
                }
                // The real minimum, not cheapPrice (25th percentile, only for coloring).
                val from = state.minPrice
                    ?.let { stringResource(Res.string.sheet_from_price, formatPrice(it, state.filters.fuel)) }.orEmpty()
                Text(
                    // During the first load there is no "0 stations": it is not yet known how many there are.
                    if (state.loading) {
                        stringResource(Res.string.sheet_searching)
                    } else {
                        resultsSummary(state.results.size, scope, texts) + from
                    },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Without a position (location or chosen place) only ordering by price makes sense: Best and Near need distance.
                val withPosition = state.hasSearchPosition
                ConnectedButtons(
                    options = SortOrder.entries,
                    selected = state.shownSortOrder,
                    label = { texts.sortLabel(it) },
                    onSelection = { if (it != state.shownSortOrder) onSortOrderChange(it) },
                    enabled = { withPosition || it == SortOrder.PRICE },
                    disabledDescription = if (withPosition) null else stringResource(Res.string.sheet_enable_location)
                )
            }

            when {
                showInitialLoad(state.loading, state.placePicker.prompt) ->
                    InitialLoad(state.location, Modifier.padding(Spacing.screen))
                // Loading under the place dialog: the notice yields (A-20) and neither "no results" nor the list show.
                state.loading -> Unit
                state.error != null && state.date.isEmpty() -> Message(
                    title = stringResource(Res.string.sheet_load_error),
                    text = state.error.asString(),
                    modifier = Modifier.padding(Spacing.screen)
                ) {
                    Button(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
                }
                state.results.isEmpty() -> NoResults(
                    state = state,
                    onViewAll = onViewAll,
                    onClear = onClearFilters,
                    modifier = Modifier.padding(Spacing.screen)
                )
                else -> PagedList(
                    results = state.results,
                    fuel = state.filters.fuel,
                    resetKey = state.filters to state.hasSearchPosition,
                    zone = state.zone,
                    priceGroups = state.priceGroups,
                    labels = rowLabelsFor(state.shownSortOrder),
                    selectedId = markedId,
                    currentMinute = currentMinute,
                    tankLiters = state.filters.vehicle.fillLitersFor(state.filters.fuel),
                    onStationClick = onStationClick,
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.item,
                        bottom = Spacing.item + navInset
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
