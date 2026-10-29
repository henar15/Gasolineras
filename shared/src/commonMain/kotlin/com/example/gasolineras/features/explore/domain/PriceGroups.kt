package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.StationItem
import kotlin.math.round

/** A run of [size] consecutive results from index [from] that share [price] to the thousandth. */
data class PriceGroup(val from: Int, val size: Int, val price: Double)

/**
 * The ties in an already sorted list: runs of two or more consecutive stations with the same price (to three decimals,
 * the precision the Ministry publishes) and the same open/closed state, because closed ones are sorted last and are
 * not a tie with the open ones. Only consecutive runs are grouped, so the order is never changed: by price the ties are
 * all together and by distance they are the rare runs that happen to be adjacent. [SortOrder.BEST] has no groups.
 */
fun priceGroups(results: List<StationItem>, order: SortOrder): List<PriceGroup> {
    if (order == SortOrder.BEST) return emptyList()
    val groups = ArrayList<PriceGroup>()
    var from = 0
    while (from < results.size) {
        var until = from + 1
        while (until < results.size && results[until].tiesWith(results[from])) until++
        if (until - from >= 2) groups.add(PriceGroup(from, until - from, results[from].price))
        from = until
    }
    return groups
}

private fun StationItem.tiesWith(other: StationItem): Boolean =
    closed == other.closed && thousandths(price) == thousandths(other.price)

private fun thousandths(price: Double): Long = round(price * 1000).toLong()
