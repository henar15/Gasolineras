package com.example.gasolineras.features.explore.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The sizes the layers of the screen agree on. */
@Immutable
internal class ExploreLayout(
    val totalHeight: Dp,
    val totalHeightPx: Float,
    val navInset: Dp,
    /** Real bottom edge of the floating header: status bar + top padding + search field and chips. */
    val headerBorder: Dp,
    val peekHeight: Dp,
    /** Gap covered by the sheet at the anchor it is heading to. */
    val mapLower: Dp
)

/**
 * Height the sheet covers at [anchorPositionPx], measured from the top of a layout [totalHeightPx] tall.
 * The anchors catch up with the window one frame late, so after a size change the anchor may belong to the previous
 * height: the result is clamped to 0 (a negative padding crashes Compose) and a missing anchor ([Float.NaN]) counts as 0.
 */
internal fun coveredHeightPx(totalHeightPx: Float, anchorPositionPx: Float): Float =
    if (anchorPositionPx.isNaN()) 0f else (totalHeightPx - anchorPositionPx).coerceAtLeast(0f)

/**
 * Top of the list when there is no map. The "Unsaved changes" bar and the update indicator are overlays laid out
 * under the header (they float over the map); without a map the list must start below them, or they cover its first
 * row (the order buttons).
 */
internal fun listPanelTop(headerBorder: Dp, indicatorGap: Dp, barGap: Dp): Dp =
    headerBorder + 8.dp + indicatorGap + barGap
