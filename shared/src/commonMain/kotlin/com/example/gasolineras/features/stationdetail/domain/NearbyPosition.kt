package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.Zone
import com.example.gasolineras.core.domain.ZonePosition

/**
 * Where the station [stationId] stands among the stations loaded nearby ([nearby], the zone of the list). Only when the
 * detail shows the [explored] fuel and the station is one of them: a station opened from far away (favorites, a route)
 * or on another fuel has no nearby position.
 */
fun nearbyPosition(
    stationId: String,
    fuel: FuelType,
    price: Double?,
    nearby: List<StationItem>,
    explored: FuelType
): ZonePosition? {
    if (price == null || fuel != explored || nearby.none { it.station.id == stationId }) return null
    return Zone(nearby.map { it.price }).positionOf(price)
}
