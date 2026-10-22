package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationItem
import kotlin.math.abs

/** Below this (half a cent per liter) a price counts as "the average". */
const val PRICE_TOLERANCE = 0.005

/** Prices closer than this (a thousandth is the Ministry's resolution) are the same price when ranking. */
private const val TIE_TOLERANCE = 0.0005

/** Ranking needs at least this many stations around to say "cheap" or "expensive". */
private const val MIN_RANKED = 4
private const val QUARTILES = 4

/** How the station's price compares with the stations around it and with its province. */
data class StationComparison(
    val price: Double?,
    val level: PriceLevel,
    /** Position by price among the stations of its province (1 = cheapest, ties share it); null if not ranked. */
    val rank: Int?,
    val total: Int,
    val cheapest: StationItem?
)

/**
 * Compares [station] with the [candidates] that sell [fuel] in its own province (the same universe as the province
 * average, whatever filters the list had). Prices closer than [TIE_TOLERANCE] count as equal: a tie shares its rank, and
 * a station tied at the lowest price is its own cheapest, so nobody is told they pay "0.000 more".
 *
 * @param distanceTo distance from the user to a station, only asked for the cheapest one.
 */
fun compareStation(
    station: Station,
    fuel: FuelType,
    average: ProvincialAverage?,
    candidates: List<Station>,
    distanceTo: (Station) -> Double?
): StationComparison {
    val price = station.prices[fuel]
    val around = candidates.filter { it.province == station.province && it.prices[fuel] != null }
    if (price == null || around.none { it.id == station.id }) {
        return StationComparison(price, levelOf(price, null, 0, average), null, 0, null)
    }
    val rank = around.count { price - it.prices.getValue(fuel) > TIE_TOLERANCE } + 1
    val lowest = around.minBy { it.prices.getValue(fuel) }
    val cheapest = if (price - lowest.prices.getValue(fuel) <= TIE_TOLERANCE) station else lowest
    val cheapestItem = StationItem(cheapest, cheapest.prices.getValue(fuel), distanceTo(cheapest))
    return StationComparison(price, levelOf(price, rank, around.size, average), rank, around.size, cheapestItem)
}

private fun levelOf(price: Double?, rank: Int?, total: Int, average: ProvincialAverage?): PriceLevel = when {
    price == null -> PriceLevel.NORMAL
    rank != null && total >= MIN_RANKED -> when {
        rank <= (total + QUARTILES - 1) / QUARTILES -> PriceLevel.CHEAP
        rank > total * (QUARTILES - 1) / QUARTILES -> PriceLevel.EXPENSIVE
        else -> PriceLevel.NORMAL
    }
    average != null && abs(price - average.average) >= PRICE_TOLERANCE ->
        if (price < average.average) PriceLevel.CHEAP else PriceLevel.EXPENSIVE
    else -> PriceLevel.NORMAL
}
