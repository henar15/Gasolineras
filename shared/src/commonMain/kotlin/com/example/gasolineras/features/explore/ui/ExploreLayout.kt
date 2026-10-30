package com.example.gasolineras.features.explore.ui

import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.components.SheetAnchor

/** Gap between the bottom of the floating header and the top of the expanded sheet. */
internal val SHEET_TOP_GAP = 8.dp

/** The sizes the layers of the screen agree on. */
@Immutable
internal class ExploreLayout(
    val totalHeight: Dp,
    val totalHeightPx: Float,
    val navInset: Dp,
    /** Real bottom edge of the floating header: status bar + top padding + search field and chips. */
    val headerBorder: Dp,
    val peekHeight: Dp,
    /**
     * The sheet's anchors, computed in the same composition as [mapLower] from the same sizes: after a rotation the
     * map and the sheet never use anchors of different heights (R1c, option B).
     */
    val sheetAnchors: DraggableAnchors<SheetAnchor>,
    /** Gap covered by the sheet at the anchor it is heading to. */
    val mapLower: Dp
)

/**
 * The anchor whose gap the map frames while the sheet heads to [target]. EXPANDED counts as HALF: it leaves almost no
 * map and would take the center and the scale to the extreme.
 */
internal fun mapGapAnchor(target: SheetAnchor): SheetAnchor =
    if (target == SheetAnchor.EXPANDED) SheetAnchor.HALF else target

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

/**
 * Whether the floating header (search field and fuel chips) is on screen (A-16). It steps aside while a station's
 * detail fills the sheet, or the panel without a map, so it does not cover the detail; an open search panel keeps it.
 */
internal fun headerVisible(detailShown: Boolean, searchPanelOpen: Boolean): Boolean = !detailShown || searchPanelOpen
