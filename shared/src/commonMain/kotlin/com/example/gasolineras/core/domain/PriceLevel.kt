package com.example.gasolineras.core.domain

enum class PriceLevel { CHEAP, NORMAL, EXPENSIVE }

/** Cheap = lower quartile of the results; expensive = upper quartile. */
fun priceLevel(price: Double, cheap: Double?, expensive: Double?): PriceLevel = when {
    cheap == null || expensive == null || cheap >= expensive -> PriceLevel.NORMAL
    price <= cheap -> PriceLevel.CHEAP
    price >= expensive -> PriceLevel.EXPENSIVE
    else -> PriceLevel.NORMAL
}
