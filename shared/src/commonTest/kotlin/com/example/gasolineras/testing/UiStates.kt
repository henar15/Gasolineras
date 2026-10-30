package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType

/** Object mothers for the states the UI tests feed to the stateless screens; every argument has a default. */
fun aFavorite(
    id: String = "1",
    name: String = "REPSOL",
    locality: String = "MADRID",
    fuel: FuelType = FuelType.GASOLINE_95_E5,
    threshold: Double? = null
) = Favorite(id = id, name = name, locality = locality, provinceId = "28", fuel = fuel, threshold = threshold)

fun aRefuel(
    id: String = "1",
    dateMs: Long = 1_700_000_000_000L,
    fuel: FuelType = FuelType.GASOLINE_95_E5,
    liters: Double = 40.0,
    pricePerLiter: Double = 1.5,
    odometerKm: Int? = 10_000
) = Refuel(id = id, dateMs = dateMs, fuel = fuel, liters = liters, pricePerLiter = pricePerLiter, odometerKm = odometerKm)

fun aProfile(
    id: String = "a",
    name: String = "Furgo",
    type: VehicleType = VehicleType.VAN,
    fuel: FuelType = FuelType.DIESEL_A
) = VehicleProfile(id = id, name = name, type = type, vehicle = Vehicle(), search = SearchPreferences(fuel))
