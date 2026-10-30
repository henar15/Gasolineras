package com.example.gasolineras.features.stationdetail.domain

import kotlin.math.abs

enum class TrendDirection { DOWN, UP, STABLE }

/** How the price moved over the history shown: the [direction] and by how much ([amount], always positive). */
data class TrendChange(val direction: TrendDirection, val amount: Double)

/**
 * From the first to the last point of [points] (A-22). Below [PRICE_TOLERANCE] it is stable, so a rounding never reads
 * as a change; with fewer than two points there is no trend.
 */
fun trendChange(points: List<PricePoint>): TrendChange? {
    if (points.size < 2) return null
    val diff = points.last().price - points.first().price
    return when {
        abs(diff) < PRICE_TOLERANCE -> TrendChange(TrendDirection.STABLE, 0.0)
        diff < 0 -> TrendChange(TrendDirection.DOWN, -diff)
        else -> TrendChange(TrendDirection.UP, diff)
    }
}
