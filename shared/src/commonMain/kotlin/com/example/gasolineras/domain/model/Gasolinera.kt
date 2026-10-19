package com.example.gasolineras.domain.model

import com.example.gasolineras.domain.util.withoutAccents

/**
 * [principal] = aparece como chip en la pantalla de lista; el resto va en el menu "Otros".
 * [idProducto] = ID del Ministerio (Listados/ProductosPetroliferos), para pedir el historico.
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

    /** "gasolina" o "diésel", para frases ("con gasolina", "con diésel"). */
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
    /** Codigo INE de la provincia ("05" = Avila). */
    val provinceId: String,
    /** ID interno del Ministerio (no INE): sirve para pedir el historico del municipio. */
    val municipalityId: String,
    /** Lado de la carretera: "D", "I" o "N"/vacio si no aplica. */
    val margin: String,
    val schedule: String,
    val latitude: Double?,
    val longitude: Double?,
    val prices: Map<FuelType, Double>
) {
    val opens24h: Boolean = schedule.contains("24H", ignoreCase = true)

    /** Texto de busqueda ya sin tildes: se normaliza una vez por estacion, no en cada tecla. */
    private val searchKey: String by lazy {
        withoutAccents(listOf(locality, municipality, province, brandLabel, address).joinToString("|"))
    }

    /**
     * Busqueda de texto libre por poblacion, provincia, rotulo, direccion o codigo postal, sin
     * tildes ni mayusculas. [normalizado] permite normalizar la consulta una sola vez para miles.
     */
    fun isMatch(text: String, normalized: String = withoutAccents(text)): Boolean =
        searchKey.contains(normalized) || postalCode.startsWith(text)
}

data class StationListing(
    val date: String,
    val stations: List<Station>
)
