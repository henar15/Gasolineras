package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.features.explore.domain.StationSelection

/**
 * Whether the tools button (FAB) is offered. It hides while a station's detail fills the sheet or, without a map, the
 * single panel: the detail has its own action bar at the bottom (directions, share, favorite) and the FAB would sit on
 * the last of them. With two panes the detail is in the right pane and the FAB stays over the list.
 */
internal fun toolsMenuShown(selection: StationSelection, detailInSheet: Boolean): Boolean =
    selection.sheetDetailId(detailInSheet) == null
