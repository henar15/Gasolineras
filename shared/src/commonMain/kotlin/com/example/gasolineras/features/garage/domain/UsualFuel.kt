package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle

/**
 * The fuel Explore opens with after the car goes from [old] to [fresh]. Switching the LPG on opens on LPG (a bifuel
 * is driven on LPG); switching it off from LPG goes back to the gasoline; a new base fuel replaces the old one when it
 * was the usual one. Any other change leaves [fuel] alone.
 */
fun searchFuelAfter(old: Vehicle, fresh: Vehicle, fuel: FuelType): FuelType = when {
    !old.bifuelLpg && fresh.bifuelLpg -> FuelType.LPG
    old.bifuelLpg && !fresh.bifuelLpg && fuel == FuelType.LPG -> fresh.baseFuel
    fresh.bifuelLpg && fuel == old.baseFuel -> fresh.baseFuel
    else -> fuel
}
