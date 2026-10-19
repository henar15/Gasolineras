package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station

/** Gasolinera con valores por defecto en todos los campos: cada test cambia solo lo que mira. */
internal fun testStation(
    id: String = "1",
    brandLabel: String = "G$id",
    brand: String = "OTRAS",
    address: String = "",
    postalCode: String = "28001",
    locality: String = "MADRID",
    municipality: String = locality,
    province: String = "MADRID",
    provinceId: String = "28",
    municipalityId: String = "4354",
    margin: String = "D",
    schedule: String = "",
    latitude: Double? = 40.4168,
    longitude: Double? = -3.7038,
    prices: Map<FuelType, Double> = mapOf(FuelType.GASOLINE_95_E5 to 1.70)
) = Station(
    id = id, brandLabel = brandLabel, brand = brand, address = address, postalCode = postalCode,
    locality = locality, municipality = municipality, province = province, provinceId = provinceId,
    municipalityId = municipalityId, margin = margin, schedule = schedule, latitude = latitude, longitude = longitude,
    prices = prices
)
