package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.TYPICAL_TANK_FRACTION
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.fillLitersFor
import com.example.gasolineras.core.domain.isSoldByLiter
import com.example.gasolineras.core.domain.realCost

/**
 * Where refuelling on the route comes out cheapest: a typical fill-up there plus the fuel of leaving the road and
 * coming back ([realCost]). For a fuel sold by the kilo the car has no tank of it to fill, so it is just the price.
 */
fun bestStop(stations: List<RouteStation>, vehicle: Vehicle, fuel: FuelType): RouteStation? {
    if (!fuel.isSoldByLiter) return stations.minByOrNull { it.price }
    val liters = vehicle.fillLitersFor(fuel) * TYPICAL_TANK_FRACTION
    val consumption = vehicle.consumptionFor(fuel)
    return stations.minByOrNull { realCost(it.price, it.detourKm, liters, consumption) }
}
