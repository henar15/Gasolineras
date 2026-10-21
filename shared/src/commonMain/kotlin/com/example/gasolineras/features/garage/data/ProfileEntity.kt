package com.example.gasolineras.features.garage.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * A car profile as it is stored, flat: one column per field of the car and of what Explore starts with. [position]
 * keeps the order the cars were created in; exactly one row has [active] set (the repository's transactions keep it
 * so). It does not leave the data layer: the domain sees [VehicleProfile].
 */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val position: Int,
    val active: Boolean,
    val name: String,
    val type: VehicleType,
    val tankLiters: Int,
    val consumptionL100: Double,
    val bifuelLpg: Boolean,
    val baseFuel: FuelType,
    val lpgTankLiters: Int,
    val lpgConsumptionL100: Double,
    val dieselSubstitution: Double,
    val searchFuel: FuelType,
    val sortOrder: SortOrder,
    /** null = no distance limit. */
    val radiusKm: Int?,
    /** The chosen brands as a JSON array of strings; `[]` = all brands. */
    val brands: String
)

private val brandsSerializer = SetSerializer(String.serializer())

fun ProfileEntity.toDomain() = VehicleProfile(
    id = id,
    name = name,
    type = type,
    vehicle = Vehicle(
        tankLiters = tankLiters,
        consumptionL100 = consumptionL100,
        bifuelLpg = bifuelLpg,
        baseFuel = baseFuel,
        lpgTankLiters = lpgTankLiters,
        lpgConsumptionL100 = lpgConsumptionL100,
        dieselSubstitution = dieselSubstitution
    ),
    search = SearchPreferences(
        fuel = searchFuel,
        sortOrder = sortOrder,
        radiusKm = radiusKm,
        brands = Json.decodeFromString(brandsSerializer, brands)
    )
)

fun VehicleProfile.toEntity(position: Int, active: Boolean) = ProfileEntity(
    id = id,
    position = position,
    active = active,
    name = name,
    type = type,
    tankLiters = vehicle.tankLiters,
    consumptionL100 = vehicle.consumptionL100,
    bifuelLpg = vehicle.bifuelLpg,
    baseFuel = vehicle.baseFuel,
    lpgTankLiters = vehicle.lpgTankLiters,
    lpgConsumptionL100 = vehicle.lpgConsumptionL100,
    dieselSubstitution = vehicle.dieselSubstitution,
    searchFuel = search.fuel,
    sortOrder = search.sortOrder,
    radiusKm = search.radiusKm,
    brands = Json.encodeToString(brandsSerializer, search.brands)
)
