package com.example.gasolineras.features.garage.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel

/** A refuel as it is stored. It does not leave the data layer: the domain sees [Refuel]. */
@Entity(tableName = "refuels")
data class RefuelEntity(
    @PrimaryKey val id: String,
    val dateMs: Long,
    val fuel: FuelType,
    val liters: Double,
    val pricePerLiter: Double,
    val odometerKm: Int?,
    val full: Boolean,
    val station: String?
)

fun RefuelEntity.toDomain() = Refuel(id, dateMs, fuel, liters, pricePerLiter, odometerKm, full, station)

fun Refuel.toEntity() = RefuelEntity(id, dateMs, fuel, liters, pricePerLiter, odometerKm, full, station)
