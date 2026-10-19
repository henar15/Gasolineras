package com.example.gasolineras.core.domain

import kotlinx.serialization.Serializable

const val DEFAULT_RADIUS_KM = 10

/** Distances the user can pick for a search; null = no limit. */
val RADII_KM: List<Int?> = listOf(5, 10, 25, 50, null)

@Serializable
enum class SortOrder(val label: String) {
    /** Real cost: typical refuel + detour. Before "Balanced", with another formula. */
    BEST("Mejor"),
    PRICE("Barata"),
    DISTANCE("Cerca")
}

data class Filters(
    val search: String = "",
    val fuel: FuelType = FuelType.GASOLINE_95_E5,
    val sortOrder: SortOrder = SortOrder.BEST,
    /** null = no distance limit. Only applied if there is a location and no text search is in progress. */
    val radiusKm: Int? = DEFAULT_RADIUS_KM,
    /** null = no price limit. */
    val maxPrice: Double? = null,
    val only24h: Boolean = false,
    /** Empty = all brands. */
    val brands: Set<String> = emptySet(),
    /** Comes from Settings; does not count as an active filter nor is cleared when clearing. */
    val vehicle: Vehicle = Vehicle()
)
