package com.example.gasolineras.domain.model

import com.example.gasolineras.domain.util.sinTildes

/**
 * [principal] = aparece como chip en la pantalla de lista; el resto va en el menu "Otros".
 * [idProducto] = ID del Ministerio (Listados/ProductosPetroliferos), para pedir el historico.
 */
enum class Combustible(val etiqueta: String, val principal: Boolean = false, val idProducto: String) {
    GASOLINA_95_E5("Gasolina 95 E5", true, idProducto = "1"),
    GASOLINA_95_E10("Gasolina 95 E10", true, idProducto = "23"),
    GASOLINA_95_E5_PREMIUM("Gasolina 95 E5 Premium", idProducto = "20"),
    GASOLINA_95_E25("Gasolina 95 E25", idProducto = "24"),
    GASOLINA_95_E85("Gasolina 95 E85", idProducto = "25"),
    GASOLINA_98_E5("Gasolina 98 E5", true, idProducto = "3"),
    GASOLINA_98_E10("Gasolina 98 E10", idProducto = "21"),
    GASOLINA_RENOVABLE("Gasolina renovable", idProducto = "28"),
    GASOLEO_A("Di\u00e9sel A", true, idProducto = "4"),
    GASOLEO_PREMIUM("Di\u00e9sel Premium", true, idProducto = "5"),
    GASOLEO_B("Gas\u00f3leo B (agr\u00edcola)", idProducto = "6"),
    DIESEL_RENOVABLE("Di\u00e9sel renovable", idProducto = "27"),
    BIODIESEL("Biodi\u00e9sel", idProducto = "8"),
    GLP("GLP (Autogas)", true, idProducto = "17"),
    GAS_NATURAL_COMPRIMIDO("Gas natural comprimido", idProducto = "18"),
    GAS_NATURAL_LICUADO("Gas natural licuado", idProducto = "19"),
    BIOGAS_COMPRIMIDO("Biog\u00e1s comprimido", idProducto = "31"),
    BIOGAS_LICUADO("Biog\u00e1s licuado", idProducto = "32"),
    BIOETANOL("Bioetanol", idProducto = "16"),
    HIDROGENO("Hidr\u00f3geno", idProducto = "22"),
    METANOL("Metanol", idProducto = "29"),
    AMONIACO("Amon\u00edaco", idProducto = "30"),
    ADBLUE("AdBlue", idProducto = "26");

    val esDiesel: Boolean
        get() = this == GASOLEO_A || this == GASOLEO_PREMIUM || this == GASOLEO_B ||
            this == DIESEL_RENOVABLE || this == BIODIESEL

    /** "gasolina" o "diésel", para frases ("con gasolina", "con diésel"). */
    val nombreCorto: String get() = if (esDiesel) "diésel" else "gasolina"
}

data class Gasolinera(
    val id: String,
    val rotulo: String,
    val marca: String,
    val direccion: String,
    val codigoPostal: String,
    val localidad: String,
    val municipio: String,
    val provincia: String,
    /** Codigo INE de la provincia ("05" = Avila). */
    val idProvincia: String,
    /** ID interno del Ministerio (no INE): sirve para pedir el historico del municipio. */
    val idMunicipio: String,
    /** Lado de la carretera: "D", "I" o "N"/vacio si no aplica. */
    val margen: String,
    val horario: String,
    val latitud: Double?,
    val longitud: Double?,
    val precios: Map<Combustible, Double>
) {
    val abre24h: Boolean = horario.contains("24H", ignoreCase = true)

    /** Texto de busqueda ya sin tildes: se normaliza una vez por estacion, no en cada tecla. */
    private val claveBusqueda: String by lazy {
        sinTildes(listOf(localidad, municipio, provincia, rotulo, direccion).joinToString("|"))
    }

    /**
     * Busqueda de texto libre por poblacion, provincia, rotulo, direccion o codigo postal, sin
     * tildes ni mayusculas. [normalizado] permite normalizar la consulta una sola vez para miles.
     */
    fun coincide(texto: String, normalizado: String = sinTildes(texto)): Boolean =
        claveBusqueda.contains(normalizado) || codigoPostal.startsWith(texto)
}

data class ListadoGasolineras(
    val fecha: String,
    val gasolineras: List<Gasolinera>
)
