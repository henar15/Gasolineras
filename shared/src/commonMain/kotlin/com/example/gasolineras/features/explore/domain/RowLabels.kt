package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.domain.SortOrder

/**
 * Which position labels a list row writes: "the cheapest" under the price and "nearest" on the reference of the
 * savings. A screen reader always hears both; on screen each one is left out where the order already says it.
 */
data class RowLabels(val cheapest: Boolean, val nearest: Boolean) {
    /**
     * The word under the price: [word] itself, unless "the cheapest" goes unsaid or this is a later tied cheapest
     * station (which shows [PriceWord.CHEAP] on screen so the badge does not repeat on every row).
     */
    fun shownWord(word: PriceWord?, isFirstCheapest: Boolean = true): PriceWord? = when {
        word == PriceWord.CHEAPEST && !cheapest -> null
        word == PriceWord.CHEAPEST && !isFirstCheapest -> PriceWord.CHEAP
        else -> word
    }

    companion object {
        /** Outside a sorted list (the preview card of a pin), everything is written. */
        val ALL = RowLabels(cheapest = true, nearest = true)
    }
}

/**
 * By price the cheapest is the first row and by distance the nearest is: there it goes unsaid. "Best" orders by the
 * real cost of the trip, so neither has to come first and both are kept.
 */
fun rowLabelsFor(order: SortOrder): RowLabels = when (order) {
    SortOrder.PRICE -> RowLabels(cheapest = false, nearest = true)
    SortOrder.DISTANCE -> RowLabels(cheapest = true, nearest = false)
    SortOrder.BEST -> RowLabels.ALL
}
