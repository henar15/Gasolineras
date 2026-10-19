package com.example.gasolineras.core.domain

import com.example.gasolineras.core.utils.withoutAccents

/**
 * [primary] = appears as a chip on the list screen; the rest go in the "More" menu. [productId] = Ministry ID
 * (Listados/ProductosPetroliferos), to request the history.
 */
enum class FuelType(val label: String, val primary: Boolean = false, val productId: String) {
    GASOLINE_95_E5("Gasolina 95 E5", true, productId = "1"),
    GASOLINE_95_E10("Gasolina 95 E10", true, productId = "23"),
    GASOLINE_95_E5_PREMIUM("Gasolina 95 E5 Premium", productId = "20"),
    GASOLINE_95_E25("Gasolina 95 E25", productId = "24"),
    GASOLINE_95_E85("Gasolina 95 E85", productId = "25"),
    GASOLINE_98_E5("Gasolina 98 E5", true, productId = "3"),
    GASOLINE_98_E10("Gasolina 98 E10", productId = "21"),
    RENEWABLE_GASOLINE("Gasolina renovable", productId = "28"),
    DIESEL_A("Di\u00e9sel A", true, productId = "4"),
    DIESEL_PREMIUM("Di\u00e9sel Premium", true, productId = "5"),
    DIESEL_B("Gas\u00f3leo B (agr\u00edcola)", productId = "6"),
    RENEWABLE_DIESEL("Di\u00e9sel renovable", productId = "27"),
    BIODIESEL("Biodi\u00e9sel", productId = "8"),
    LPG("GLP (Autogas)", true, productId = "17"),
    CNG("Gas natural comprimido", productId = "18"),
    LNG("Gas natural licuado", productId = "19"),
    BIOGAS_CNG("Biog\u00e1s comprimido", productId = "31"),
    BIOGAS_LNG("Biog\u00e1s licuado", productId = "32"),
    BIOETHANOL("Bioetanol", productId = "16"),
    HYDROGEN("Hidr\u00f3geno", productId = "22"),
    METHANOL("Metanol", productId = "29"),
    AMMONIA("Amon\u00edaco", productId = "30"),
    ADBLUE("AdBlue", productId = "26");

    val isDiesel: Boolean
        get() = this == DIESEL_A || this == DIESEL_PREMIUM || this == DIESEL_B ||
            this == RENEWABLE_DIESEL || this == BIODIESEL

    /** "gasolina" or "diésel", for phrases ("con gasolina", "con diésel"). */
    val shortName: String get() = if (isDiesel) "diésel" else "gasolina"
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
