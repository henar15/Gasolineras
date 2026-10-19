package com.example.gasolineras.features.favorites.domain

import com.example.gasolineras.core.domain.FuelType
import kotlinx.serialization.Serializable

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
