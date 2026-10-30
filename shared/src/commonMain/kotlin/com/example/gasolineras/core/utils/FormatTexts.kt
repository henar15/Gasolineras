package com.example.gasolineras.core.utils

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SortOrder

/**
 * The words the formatting functions put in their sentences. They are plain data so those functions stay pure and
 * testable without Compose: the UI builds one with `rememberFormatTexts()` and code outside Compose (alerts, widget)
 * with `loadFormatTexts()`; both read the language resources. Sentences are assembled from pieces (prefixes and
 * lists) instead of templates, so they need no placeholder handling. The pieces carry no trailing space (resources
 * trim it): the functions join them with one.
 */
data class FormatTexts(
    /** Short day names, Monday first: "Lun" … "Dom". */
    val daysShort: List<String>,
    /** Day names inside a sentence, Monday first: "lunes" … "domingo". */
    val daysLong: List<String>,
    /** The schedule line when the station is always open: "Abierto 24 h". */
    val scheduleOpen24h: String,
    val scheduleMissing: String,
    /** The hours of a 24 h range inside a schedule line: "24 h". */
    val hours24: String,
    /** "Abierta 24 h" */
    val open24h: String,
    val opensUntilMidnight: String,
    /** "Abierta · cierra a las", followed by the time. */
    val closesAtPrefix: String,
    /** "Cerrada · abre", followed by [onDayPrefix] and the day when there is one, then [atPrefix] and the time. */
    val closedOpensPrefix: String,
    val onDayPrefix: String,
    val atPrefix: String,
    /** The card version: "Cierra" followed by the time. */
    val shortClosesPrefix: String,
    /** The card version: "Abre" followed by the day (lowercase) and the time. */
    val shortOpensPrefix: String,
    /** "Sin gasolineras", "gasolinera" (one), "gasolineras" (several) and the scopes that follow them. */
    val stationsNone: String,
    val stationOne: String,
    val stationsMany: String,
    val scopeNear: String,
    val scopeArea: String,
    val scopeCountry: String,
    val fuelLabels: Map<FuelType, String>,
    /** "gasolina" and "diésel", for phrases ("con gasolina", "con diésel"). */
    val gasolinePhrase: String,
    val dieselPhrase: String,
    val sortLabels: Map<SortOrder, String>,
    /** What a profile or favorite with no name of its own is called. */
    val defaultProfileName: String,
    val defaultFavoriteName: String
) {
    fun fuelLabel(fuel: FuelType): String = fuelLabels.getValue(fuel)

    fun fuelPhrase(fuel: FuelType): String = if (fuel.isDiesel) dieselPhrase else gasolinePhrase

    fun sortLabel(order: SortOrder): String = sortLabels.getValue(order)

    /** The stored name is blank until the user writes one: then the default name of the current language shows. */
    fun profileName(stored: String): String = stored.ifBlank { defaultProfileName }

    fun favoriteName(stored: String): String = stored.ifBlank { defaultFavoriteName }
}
