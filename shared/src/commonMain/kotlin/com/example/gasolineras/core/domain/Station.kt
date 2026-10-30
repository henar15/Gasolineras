package com.example.gasolineras.core.domain

import com.example.gasolineras.core.utils.withoutAccents

/**
 * [primary] = appears as a chip on the list screen; the rest go in the "More" menu. [productId] = Ministry ID
 * (Listados/ProductosPetroliferos), to request the history.
 */
enum class FuelType(val primary: Boolean = false, val productId: String) {
    GASOLINE_95_E5(true, productId = "1"),
    GASOLINE_95_E10(true, productId = "23"),
    GASOLINE_95_E5_PREMIUM(productId = "20"),
    GASOLINE_95_E25(productId = "24"),
    GASOLINE_95_E85(productId = "25"),
    GASOLINE_98_E5(true, productId = "3"),
    GASOLINE_98_E10(productId = "21"),
    RENEWABLE_GASOLINE(productId = "28"),
    DIESEL_A(true, productId = "4"),
    DIESEL_PREMIUM(true, productId = "5"),
    DIESEL_B(productId = "6"),
    RENEWABLE_DIESEL(productId = "27"),
    BIODIESEL(productId = "8"),
    LPG(true, productId = "17"),
    CNG(productId = "18"),
    LNG(productId = "19"),
    BIOGAS_CNG(productId = "31"),
    BIOGAS_LNG(productId = "32"),
    BIOETHANOL(productId = "16"),
    HYDROGEN(productId = "22"),
    METHANOL(productId = "29"),
    AMMONIA(productId = "30"),
    ADBLUE(productId = "26");

    val isDiesel: Boolean
        get() = this == DIESEL_A || this == DIESEL_PREMIUM || this == DIESEL_B ||
            this == RENEWABLE_DIESEL || this == BIODIESEL
}

data class Station(
    val id: String,
    val brandLabel: String,
    val brand: String,
    val address: String,
    val postalCode: String,
    val locality: String,
    val municipality: String,
    val province: String,
    /** INE code of the province ("05" = Avila). */
    val provinceId: String,
    /** Internal Ministry ID (not INE): used to request the municipality history. */
    val municipalityId: String,
    /** Side of the road: "D", "I" or "N"/empty if not applicable. */
    val margin: String,
    val schedule: String,
    val latitude: Double?,
    val longitude: Double?,
    val prices: Map<FuelType, Double>
) {
    val opens24h: Boolean = schedule.contains("24H", ignoreCase = true)

    /** Search text already without accents: normalized once per station, not on every keystroke. */
    private val searchKey: String by lazy {
        withoutAccents(listOf(locality, municipality, province, brandLabel, address).joinToString("|"))
    }

    /**
     * Free-text search by town, province, label, address or postal code, without accents or uppercase. [normalized]
     * lets the query be normalized once for thousands of stations.
     */
    fun isMatch(text: String, normalized: String = withoutAccents(text)): Boolean =
        searchKey.contains(normalized) || postalCode.startsWith(text)
}

data class StationListing(
    val date: String,
    val stations: List<Station>
)
