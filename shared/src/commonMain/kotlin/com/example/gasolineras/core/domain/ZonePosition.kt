package com.example.gasolineras.core.domain

import kotlin.math.round

/** The word that says where a price stands in its zone, so the level never depends on color alone. */
enum class PriceWord { CHEAPEST, CHEAP, AVERAGE, EXPENSIVE }

/**
 * Where a price stands in a [Zone]: [rank] is one plus the number of strictly cheaper prices, [total] the size of the
 * zone and [tiedWith] how many other stations in it have the same price.
 */
data class ZonePosition(val rank: Int, val total: Int, val tiedWith: Int, val word: PriceWord)

/**
 * The zone is the population of loaded results near the user. The list and the detail read the same rule from here, so
 * they say the same thing. The levels reuse [priceBands]; prices tie when equal to the thousandth.
 */
class Zone(prices: List<Double>) {
    private val thousandths: LongArray = prices.map(::thousandths).sorted().toLongArray()
    private val bands: PriceBands = priceBands(prices)

    /** null when the zone is empty. */
    fun positionOf(price: Double): ZonePosition? {
        if (thousandths.isEmpty()) return null
        val key = thousandths(price)
        val below = firstIndexNotBelow(key)
        val upTo = firstIndexAbove(key)
        val word = when {
            key <= thousandths.first() -> PriceWord.CHEAPEST
            else -> when (priceLevel(price, bands.cheap, bands.expensive)) {
                PriceLevel.CHEAP -> PriceWord.CHEAP
                PriceLevel.NORMAL -> PriceWord.AVERAGE
                PriceLevel.EXPENSIVE -> PriceWord.EXPENSIVE
            }
        }
        val tiedWith = maxOf(upTo - below - 1, 0)
        return ZonePosition(rank = below + 1, total = thousandths.size, tiedWith = tiedWith, word = word)
    }

    // The state that holds a zone is compared on every emission: two zones are equal when they hold the same prices.
    override fun equals(other: Any?): Boolean = other is Zone && thousandths.contentEquals(other.thousandths)

    override fun hashCode(): Int = thousandths.contentHashCode()

    private fun firstIndexNotBelow(key: Long): Int = partition { it < key }

    private fun firstIndexAbove(key: Long): Int = partition { it <= key }

    /** Binary search for the first index where [isBefore] stops holding (the array is sorted). */
    private fun partition(isBefore: (Long) -> Boolean): Int {
        var low = 0
        var high = thousandths.size
        while (low < high) {
            val mid = (low + high) / 2
            if (isBefore(thousandths[mid])) low = mid + 1 else high = mid
        }
        return low
    }
}

private const val THOUSANDTHS_PER_UNIT = 1000

/** A price in thousandths of a euro, the precision the Ministry publishes: what ties are compared on. */
internal fun thousandths(price: Double): Long = round(price * THOUSANDTHS_PER_UNIT).toLong()
