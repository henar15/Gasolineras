package com.example.gasolineras.features.favorites.domain

import com.example.gasolineras.core.domain.FuelType
import kotlinx.serialization.Serializable

/** Station followed by the user, with an optional notice when [fuel] drops below [threshold]. */
@Serializable
data class Favorite(
    val id: String,
    val name: String,
    val locality: String,
    /** To download only its province when checking prices in the background. */
    val provinceId: String,
    val fuel: FuelType,
    val threshold: Double? = null,
    /** This drop has already been notified; it is re-armed when the price goes back above the threshold. */
    val notified: Boolean = false
)
