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

/** Gasolinera seguida por el usuario, con aviso opcional cuando [combustible] baja de [umbral]. */
@Serializable
data class Favorite(
    val id: String,
    val name: String,
    val locality: String,
    /** Para descargar solo su provincia al comprobar precios en segundo plano. */
    val provinceId: String,
    val fuel: FuelType,
    val threshold: Double? = null,
    /** Ya se aviso de esta bajada; se rearma cuando el precio vuelve a superar el umbral. */
    val notified: Boolean = false
)
