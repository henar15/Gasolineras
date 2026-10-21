package com.example.gasolineras.features.explore.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp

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
