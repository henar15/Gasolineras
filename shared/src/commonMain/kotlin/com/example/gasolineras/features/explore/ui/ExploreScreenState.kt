package com.example.gasolineras.features.explore.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.platform.CameraRequest
import com.example.gasolineras.core.utils.GeoCoordinate
import kotlinx.coroutines.flow.first

/** Sheet handle: 10 dp + 4 dp + 10 dp. */
internal val HANDLE_HEIGHT = 24.dp

/** Minimum height of the summary header (summary + order buttons); it is measured and grows until it fits. */
internal val SUMMARY_HEIGHT = 72.dp

private const val SEARCH_ROW_HEIGHT_DP = 56
private const val CHIPS_HEIGHT_DP = 76
private const val HEADER_GAP_DP = 8

/** What the sheet shows. The list carries the selection it was painted with. */
internal sealed interface SheetView {
    data class StationList(val selection: String?) : SheetView
    data class Detail(val id: String) : SheetView
}

/**
 * Everything the Explore screen remembers about itself: what is selected, which panels are open and the measured sizes
 * that keep the map, the header and the sheet aligned. The part that must survive recreation is saved; the rest
 * (menu, measures, camera) starts clean.
 */
@Stable
internal class ExploreScreenState(saved: Saved) {

    /** The saveable part. [resetHandled] is the last profile reset this screen reacted to. */
    data class Saved(
        val mapSelection: String? = null,
        val viewFullDetail: Boolean = false,
        val showFilters: Boolean = false,
        val showProfileSelector: Boolean = false,
        val initialFramingDone: Boolean = false,
        val resetHandled: Int = 0
    )

    var mapSelection by mutableStateOf(saved.mapSelection)
    var viewFullDetail by mutableStateOf(saved.viewFullDetail)
    var showFilters by mutableStateOf(saved.showFilters)
    var showProfileSelector by mutableStateOf(saved.showProfileSelector)

    /** The framing of all the points happens once when the first ones arrive; filters do not re-frame. */
    var initialFramingDone by mutableStateOf(saved.initialFramingDone)
    var resetHandled by mutableStateOf(saved.resetHandled)

    var focusedSearch by mutableStateOf(false)

    /** Without saveable: on recreation (rotation) the menu starts closed. */
    var fabMenuExpanded by mutableStateOf(false)

    // Search field and chips are measured separately (not their container): the suggestions panel takes the place of
    // the chips, but neither its size nor its animation must move the map or the anchors.
    var searchHeight by mutableStateOf(SEARCH_ROW_HEIGHT_DP.dp)
    var chipsHeight by mutableStateOf(CHIPS_HEIGHT_DP.dp)
    var selectionCardHeight by mutableStateOf(0.dp)

    /**
     * Measured height of the list-mode header; never below [SUMMARY_HEIGHT] so the peek does not change with the normal
     * font. It keeps the last value when hidden (it is measured again on return).
     */
    var summaryHeight by mutableStateOf(SUMMARY_HEIGHT)

    /** Each new id moves the camera once (without saveable: not repeated on recreation). */
    var cameraRequest by mutableStateOf<CameraRequest?>(null)

    /** Camera center after a gesture, if it is far enough from the current search center. */
    var pendingArea by mutableStateOf<GeoCoordinate?>(null)

    /**
     * After tapping "Search this area": the pill stays visible (compact, with an indicator) until the load it causes
     * finishes. [pendingArea] is already null at that point.
     */
    var searchingArea by mutableStateOf(false)

    /** The load in progress was requested by the pill: its haptic is given by the pill, not by the general notices. */
    var areaLoad by mutableStateOf(false)

    // Height of the search container versus its row: if it is larger, the panel is open or closing and the header must
    // stay above the sheet.
    var containerHeightPx by mutableIntStateOf(0)
    var searchRowHeightPx by mutableIntStateOf(0)
    val grownContainer: Boolean by derivedStateOf { containerHeightPx > searchRowHeightPx + 1 }

    val headerHeight: Dp get() = searchHeight + HEADER_GAP_DP.dp + chipsHeight

    fun requestCamera(point: GeoCoordinate? = null, framePoints: Boolean = false) {
        cameraRequest = CameraRequest((cameraRequest?.id ?: 0) + 1, point, framePoints)
    }

    /** Every profile really applied closes the detail, the selection, the pending area and the area search. */
    fun reset() {
        viewFullDetail = false
        mapSelection = null
        pendingArea = null
        searchingArea = false
    }

    fun closeDetail() {
        viewFullDetail = false
    }

    /** Opens the detail of [id] in the sheet (from another detail or from a list row). */
    fun openDetailOf(id: String) {
        mapSelection = id
        viewFullDetail = true
    }

    fun toSaved() = Saved(
        mapSelection, viewFullDetail, showFilters, showProfileSelector, initialFramingDone, resetHandled
    )
}

private val ExploreScreenStateSaver: Saver<ExploreScreenState, Any> = listSaver(
    save = {
        val s = it.toSaved()
        listOf(
            s.mapSelection, s.viewFullDetail, s.showFilters, s.showProfileSelector, s.initialFramingDone, s.resetHandled
        )
    },
    restore = {
        ExploreScreenState(
            ExploreScreenState.Saved(
                mapSelection = it[0] as String?,
                viewFullDetail = it[1] as Boolean,
                showFilters = it[2] as Boolean,
                showProfileSelector = it[3] as Boolean,
                initialFramingDone = it[4] as Boolean,
                resetHandled = it[5] as Int
            )
        )
    }
)

/** [resetCount] starts the "last handled" counter: returning to Explore or rotating does not repeat a reset. */
@Composable
internal fun rememberExploreScreenState(resetCount: Int): ExploreScreenState =
    rememberSaveable(saver = ExploreScreenStateSaver) {
        ExploreScreenState(ExploreScreenState.Saved(resetHandled = resetCount))
    }
