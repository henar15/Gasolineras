package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.utils.FormatTexts

/** The Spanish texts, as the app ships them in `values/strings.xml`, for the tests of the formatting functions. */
fun spanishFormatTexts() = FormatTexts(
    daysShort = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"),
    daysLong = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"),
    scheduleOpen24h = "Abierto 24 h",
    scheduleMissing = "Horario no indicado",
    hours24 = "24 h",
    open24h = "Abierta 24 h",
    opensUntilMidnight = "Abierta · cierra a medianoche",
    closesAtPrefix = "Abierta · cierra a las ",
    closedOpensPrefix = "Cerrada · abre ",
    onDayPrefix = "el ",
    atPrefix = "a las ",
    shortClosesPrefix = "Cierra ",
    shortOpensPrefix = "Abre ",
    stationsNone = "Sin gasolineras",
    stationOne = "gasolinera",
    stationsMany = "gasolineras",
    scopeNear = "cerca",
    scopeArea = "en esta zona",
    scopeCountry = "en España",
    fuelLabels = FuelType.entries.associateWith { spanishFuelLabel(it) },
    gasolinePhrase = "gasolina",
    dieselPhrase = "diésel",
    sortLabels = mapOf(SortOrder.BEST to "Mejor", SortOrder.PRICE to "Barata", SortOrder.DISTANCE to "Cerca"),
    defaultProfileName = "Mi coche",
    defaultFavoriteName = "Gasolinera"
)

private fun spanishFuelLabel(fuel: FuelType) = when (fuel) {
    FuelType.GASOLINE_95_E5 -> "Gasolina 95 E5"
    FuelType.GASOLINE_95_E10 -> "Gasolina 95 E10"
    FuelType.GASOLINE_95_E5_PREMIUM -> "Gasolina 95 E5 Premium"
    FuelType.GASOLINE_95_E25 -> "Gasolina 95 E25"
    FuelType.GASOLINE_95_E85 -> "Gasolina 95 E85"
    FuelType.GASOLINE_98_E5 -> "Gasolina 98 E5"
    FuelType.GASOLINE_98_E10 -> "Gasolina 98 E10"
    FuelType.RENEWABLE_GASOLINE -> "Gasolina renovable"
    FuelType.DIESEL_A -> "Diésel A"
    FuelType.DIESEL_PREMIUM -> "Diésel Premium"
    FuelType.DIESEL_B -> "Gasóleo B (agrícola)"
    FuelType.RENEWABLE_DIESEL -> "Diésel renovable"
    FuelType.BIODIESEL -> "Biodiésel"
    FuelType.LPG -> "GLP (Autogas)"
    FuelType.CNG -> "Gas natural comprimido"
    FuelType.LNG -> "Gas natural licuado"
    FuelType.BIOGAS_CNG -> "Biogás comprimido"
    FuelType.BIOGAS_LNG -> "Biogás licuado"
    FuelType.BIOETHANOL -> "Bioetanol"
    FuelType.HYDROGEN -> "Hidrógeno"
    FuelType.METHANOL -> "Metanol"
    FuelType.AMMONIA -> "Amoníaco"
    FuelType.ADBLUE -> "AdBlue"
}
