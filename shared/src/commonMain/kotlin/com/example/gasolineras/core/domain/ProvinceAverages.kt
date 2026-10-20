package com.example.gasolineras.core.domain

/** Average of the fuel among the stations of the province (minimum 3 samples). */
fun provinceAverage(stations: List<Station>, province: String, fuel: FuelType): ProvincialAverage? {
    val prices = stations.filter { it.province == province }.mapNotNull { it.prices[fuel] }
    return if (prices.size >= MIN_AVERAGE_SAMPLES) ProvincialAverage(prices.average(), prices.size) else null
}

private const val MIN_AVERAGE_SAMPLES = 3
