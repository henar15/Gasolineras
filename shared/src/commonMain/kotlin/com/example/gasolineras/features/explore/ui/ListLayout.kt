package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.features.explore.domain.PriceGroup

/** Position of the first native ad and spacing between the following ones. */
internal const val FIRST_AD_POSITION = 5
internal const val AD_INTERVAL = 15

/**
 * What the results list draws, in order. A [Row] knows its place in its segment (the rounded block it belongs to): a
 * price group, or the loose rows between groups and ads.
 */
internal sealed interface ListEntry {
    data class Header(val group: PriceGroup) : ListEntry

    data class Row(val index: Int, val segmentIndex: Int, val segmentCount: Int) : ListEntry

    data class Ad(val gap: Int) : ListEntry
}

/**
 * Where the native ads go: each value is the number of rows before the ad. The first is after [first] rows and the
 * following ones [interval] rows later, counted from where the previous ad really went. An ad never goes inside a
 * price group (it would split it) nor at the end of the list: one that falls inside moves to the end of that group.
 */
internal fun nativeAdPositions(
    groups: List<PriceGroup>,
    total: Int,
    first: Int = FIRST_AD_POSITION,
    interval: Int = AD_INTERVAL
): List<Int> {
    val positions = ArrayList<Int>()
    var candidate = first
    while (candidate < total) {
        val inside = groups.firstOrNull { candidate > it.from && candidate < it.from + it.size }
        val at = if (inside != null) inside.from + inside.size else candidate
        if (at < total) positions.add(at)
        candidate = at + interval
    }
    return positions
}

/**
 * The whole list as entries, computed over all the results (not only the visible page) so a header always states the
 * full size of its group. [adPositions] are the values of [nativeAdPositions].
 */
internal fun listEntries(total: Int, groups: List<PriceGroup>, adPositions: List<Int>): List<ListEntry> {
    val headerAt = groups.associateBy { it.from }
    val adAt = adPositions.withIndex().associate { it.value to it.index }
    val breaks = (listOf(0, total) + groups.flatMap { listOf(it.from, it.from + it.size) } + adPositions)
        .filter { it in 0..total }
        .distinct()
        .sorted()
    val entries = ArrayList<ListEntry>()
    var segment = 0
    for (row in 0 until total) {
        adAt[row]?.let { entries.add(ListEntry.Ad(it)) }
        headerAt[row]?.let { entries.add(ListEntry.Header(it)) }
        while (breaks[segment + 1] <= row) segment++
        entries.add(ListEntry.Row(row, row - breaks[segment], breaks[segment + 1] - breaks[segment]))
    }
    return entries
}

/**
 * The entries up to the first row not yet shown. A header or an ad left at the end, with no row after it, waits for
 * the next page.
 */
internal fun visibleEntries(entries: List<ListEntry>, visibleRows: Int): List<ListEntry> {
    val cut = entries.indexOfFirst { it is ListEntry.Row && it.index >= visibleRows }
    val head = if (cut < 0) entries else entries.subList(0, cut)
    return head.dropLastWhile { it !is ListEntry.Row }
}
