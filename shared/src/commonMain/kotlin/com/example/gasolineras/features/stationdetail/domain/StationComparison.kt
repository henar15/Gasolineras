package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationItem
import kotlin.math.abs

/** Below this (half a cent per liter) a price counts as "the average". */
const val PRICE_TOLERANCE = 0.005

/** Ranking needs at least this many stations around to say "cheap" or "expensive". */
private const val MIN_RANKED = 4
private const val QUARTILES = 4

/** How the station's price compares with the stations around it and with its province. */
data class StationComparison(
    val price: Double?,
    val level: PriceLevel,
    /** Position by price among the results (1 = cheapest); null if the station is not ranked. */
    val rank: Int?,
    val total: Int,
    val cheapest: StationItem?
)

/**
 * [results] are the stations of the list the user was exploring, which only make sense for the fuel they were looking
 * at ([resultsFuel]); for another fuel the province [average] is the only reference.
 */
fun compareStation(
    station: Station,
    fuel: FuelType,
    average: ProvincialAverage?,
    results: List<StationItem>,
    resultsFuel: FuelType
): StationComparison {
    val price = station.prices[fuel]
    val around = if (fuel != resultsFuel) {
        emptyList()
    } else {
        results.sortedBy { it.price }.takeIf { list -> list.any { it.station.id == station.id } }.orEmpty()
    }
    val rank = around.indexOfFirst { it.station.id == station.id }.takeIf { it >= 0 }?.plus(1)
    return StationComparison(price, levelOf(price, rank, around.size, average), rank, around.size, around.firstOrNull())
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
