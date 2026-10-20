package com.example.gasolineras.core.domain

/**
 * Cheap = at or below [cheap] (lower quartile of the results); expensive = at or above [expensive] (upper
 * quartile).
 */
data class PriceBands(val cheap: Double?, val expensive: Double?)

fun priceBands(prices: List<Double>): PriceBands {
    val sorted = prices.sorted()
    return PriceBands(
        cheap = sorted.getOrNull(sorted.size / QUARTILES),
        expensive = sorted.getOrNull(sorted.size * (QUARTILES - 1) / QUARTILES)
    )
}

private const val QUARTILES = 4
