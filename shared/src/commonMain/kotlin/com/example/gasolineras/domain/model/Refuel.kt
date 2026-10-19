package com.example.gasolineras.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Refuel(
    val id: Long,
    val dateMs: Long,
    val fuel: FuelType,
    val liters: Double,
    val pricePerLiter: Double,
    /** Lectura del cuentakilometros; sin ella el repostaje cuenta para el gasto pero no para el consumo. */
    val odometerKm: Int? = null,
    /** Deposito lleno: el consumo real se calcula entre dos llenados completos. */
    val full: Boolean = true,
    val station: String? = null
) {
    val amount: Double get() = liters * pricePerLiter
}
