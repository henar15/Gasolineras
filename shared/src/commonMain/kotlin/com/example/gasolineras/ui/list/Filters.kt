package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.Vehicle
import kotlinx.serialization.Serializable

const val DEFAULT_RADIUS_KM = 10

@Serializable
enum class SortOrder(val label: String) {
    /** Coste real: repostaje tipico + desvio. Antes "Equilibrada", con otra formula. */
    BEST("Mejor"),
    PRICE("Barata"),
    DISTANCE("Cerca")
}

data class Filters(
    val search: String = "",
    val fuel: FuelType = FuelType.GASOLINE_95_E5,
    val sortOrder: SortOrder = SortOrder.BEST,
    /** null = sin limite de distancia. Solo se aplica si hay ubicacion y no se esta buscando por texto. */
    val radiusKm: Int? = DEFAULT_RADIUS_KM,
    /** null = sin limite de precio. */
    val maxPrice: Double? = null,
    val only24h: Boolean = false,
    /** Vacio = todas las marcas. */
    val brands: Set<String> = emptySet(),
    /** Viene de Ajustes; no cuenta como filtro activo ni se borra al limpiar. */
    val vehicle: Vehicle = Vehicle()
)
