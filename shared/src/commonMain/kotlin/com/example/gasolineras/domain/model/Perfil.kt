package com.example.gasolineras.domain.model

import com.example.gasolineras.ui.list.Filters
import com.example.gasolineras.ui.list.SortOrder
import com.example.gasolineras.ui.list.DEFAULT_RADIUS_KM
import kotlinx.serialization.Serializable

@Serializable
enum class VehicleType { CAR, MOTORCYCLE, VAN }

/** Con lo que arranca Explorar al cargar el perfil. */
@Serializable
data class SearchPreferences(
    val fuel: FuelType,
    val sortOrder: SortOrder = SortOrder.BEST,
    val radiusKm: Int? = DEFAULT_RADIUS_KM,
    /** Vacío = todas las marcas. */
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

/** [version]: esquema del fichero (1 = anterior al orden Mejor; los ficheros antiguos no lo tienen). Siempre al menos un perfil; [activoId] existe en [lista] (lo garantiza el repositorio). */
@Serializable
data class Profiles(val items: List<VehicleProfile>, val activeId: String, val version: Int = 1) {
    val active: VehicleProfile get() = items.firstOrNull { it.id == activeId } ?: items.first()
}

const val INITIAL_PROFILE_NAME = "Mi coche"
const val MAX_PROFILE_NAME_LENGTH = 24

/** Tiempo fuera de la app a partir del cual se vuelve al perfil (un cambio de app rápido no cuenta). */
const val PROFILE_RETURN_THRESHOLD_MS = 5 * 60_000L

/** Lo que cuenta como "cambio respecto al perfil": combustible, orden, radio y marcas. Texto, precio máximo y 24 h son exploración temporal. */
fun isModified(profile: VehicleProfile, filters: Filters): Boolean = preferencesOf(filters) != profile.search

fun preferencesOf(filters: Filters): SearchPreferences =
    SearchPreferences(filters.fuel, filters.sortOrder, filters.radiusKm, filters.brands)

fun initialProfile(vehicle: Vehicle, id: String): VehicleProfile =
    VehicleProfile(id, INITIAL_PROFILE_NAME, VehicleType.CAR, vehicle, SearchPreferences(vehicle.baseFuel))

fun shouldReturnToProfile(exitMs: Long?, nowMs: Long): Boolean =
    exitMs != null && nowMs - exitMs >= PROFILE_RETURN_THRESHOLD_MS
