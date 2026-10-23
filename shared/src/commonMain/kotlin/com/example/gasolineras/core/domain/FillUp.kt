package com.example.gasolineras.core.domain

/** What it costs to fill an empty tank of [liters]; null if no tank is configured. */
fun tankCost(price: Double, liters: Int): Double? = if (liters <= 0) null else price * liters

/** Threshold for the savings against the average to be noticeable (below it is rounding noise). */
const val MIN_VISIBLE_SAVINGS = 0.03

/** Price units cheaper than the province average, only if reliable (≥ 3 samples) and noticeable. */
fun visibleSavings(price: Double, average: Double, samples: Int): Double? {
    if (samples < 3) return null
    val savings = average - price
    return savings.takeIf { it >= MIN_VISIBLE_SAVINGS - 1e-9 }
}
