package com.example.gasolineras.core.navigation

/** From this width the list and the detail fit side by side; in landscape, from the lower one (A-03, D8). */
private const val TWO_PANE_WIDTH_DP = 720f
private const val TWO_PANE_WIDTH_LANDSCAPE_DP = 600f

/** The list's share of a two-pane window and its limits: close to the 45 % the panes had before (2026-10-30). */
private const val LIST_SHARE = 0.42f
private const val LIST_MIN_DP = 300f
private const val LIST_MAX_DP = 420f

/** Whether a window of [widthDp] × [heightDp] shows the list and the detail side by side. */
fun twoPanes(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= TWO_PANE_WIDTH_DP || (widthDp >= TWO_PANE_WIDTH_LANDSCAPE_DP && widthDp > heightDp)

/** Width of the list pane in a window [widthDp] wide; the detail takes the rest. */
fun listPaneWidth(widthDp: Float): Float = (widthDp * LIST_SHARE).coerceIn(LIST_MIN_DP, LIST_MAX_DP)

/**
 * The preferred width handed to the list-detail strategy: [listPaneWidth], but never more than half the window minus
 * the gap ([spacerDp]), or the two panes would not fit side by side and the strategy would show one.
 */
fun panePreferredWidth(widthDp: Float, spacerDp: Float): Float =
    minOf(listPaneWidth(widthDp), (widthDp - spacerDp) / 2)
