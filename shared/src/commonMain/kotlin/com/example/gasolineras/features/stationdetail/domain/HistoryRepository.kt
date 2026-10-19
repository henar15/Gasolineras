package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import kotlinx.datetime.LocalDate

data class PricePoint(val date: LocalDate, val price: Double)

/** Price evolution of a station. Throws [com.example.gasolineras.core.error.AppError]. */
interface HistoryRepository {
    /** One point every [step] days over [days] days. */
    suspend fun history(
        station: Station,
        fuel: FuelType,
        today: LocalDate,
        days: Int = 30,
        step: Int = 3
    ): List<PricePoint>

    /** One price per day over [days] days (for the best day of the week). */
    suspend fun daily(station: Station, fuel: FuelType, today: LocalDate, days: Int = 28): List<PricePoint>
}
