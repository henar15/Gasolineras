package com.example.gasolineras.core.domain

import kotlinx.serialization.Serializable

@Serializable
data class Refuel(
    val id: String,
    val dateMs: Long,
    val fuel: FuelType,
    val liters: Double,
    val pricePerLiter: Double,
    /** Odometer reading; without it the refuel counts for spending but not for consumption. */
    val odometerKm: Int? = null,
    /** Full tank: real consumption is computed between two full fill-ups. */
    val full: Boolean = true,
    val station: String? = null
) {
    val amount: Double get() = liters * pricePerLiter
}
