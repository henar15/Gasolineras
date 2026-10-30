package com.example.gasolineras.core.domain

import kotlinx.serialization.Serializable

@Serializable
enum class VehicleType { CAR, MOTORCYCLE, VAN }

/** What Explore starts with when the profile is loaded. */
@Serializable
data class SearchPreferences(
    val fuel: FuelType,
    val sortOrder: SortOrder = SortOrder.BEST,
    val radiusKm: Int? = DEFAULT_RADIUS_KM,
    /** Empty = all brands. */
    val brands: Set<String> = emptySet()
)

@Serializable
data class VehicleProfile(
    val id: String,
    val name: String,
    val type: VehicleType = VehicleType.CAR,
    val vehicle: Vehicle,
    val search: SearchPreferences
)

/** Always at least one profile; [activeId] exists in [items] (guaranteed by the repository). */
@Serializable
data class Profiles(val items: List<VehicleProfile>, val activeId: String) {
    val active: VehicleProfile get() = items.firstOrNull { it.id == activeId } ?: items.first()
}

/** A profile with no name of its own: the UI shows the default name of the current language (`FormatTexts`). */
const val INITIAL_PROFILE_NAME = ""
const val MAX_PROFILE_NAME_LENGTH = 24

/** Time away from the app after which the profile is restored (a quick app switch does not count). */
const val PROFILE_RETURN_THRESHOLD_MS = 5 * 60_000L

/**
 * What counts as a "change relative to the profile": fuel, order, radius and brands. Text, maximum price and 24 h are
 * temporary exploration.
 */
fun isModified(profile: VehicleProfile, filters: Filters): Boolean = preferencesOf(filters) != profile.search

fun preferencesOf(filters: Filters): SearchPreferences =
    SearchPreferences(filters.fuel, filters.sortOrder, filters.radiusKm, filters.brands)

fun initialProfile(vehicle: Vehicle, id: String): VehicleProfile =
    VehicleProfile(id, INITIAL_PROFILE_NAME, VehicleType.CAR, vehicle, SearchPreferences(vehicle.baseFuel))

fun shouldReturnToProfile(exitMs: Long?, nowMs: Long): Boolean =
    exitMs != null && nowMs - exitMs >= PROFILE_RETURN_THRESHOLD_MS
