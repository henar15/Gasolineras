package com.example.gasolineras.domain.model

/** [principal] = aparece como chip en la pantalla de lista; el resto va en el menu "Otros". */
enum class Combustible(val etiqueta: String, val principal: Boolean = false) {
    GASOLINA_95_E5("Gasolina 95 E5", true),
    GASOLINA_95_E10("Gasolina 95 E10", true),
    GASOLINA_95_E5_PREMIUM("Gasolina 95 E5 Premium"),
    GASOLINA_95_E25("Gasolina 95 E25"),
    GASOLINA_95_E85("Gasolina 95 E85"),
    GASOLINA_98_E5("Gasolina 98 E5", true),
    GASOLINA_98_E10("Gasolina 98 E10"),
    GASOLINA_RENOVABLE("Gasolina renovable"),
    GASOLEO_A("Di\u00e9sel A", true),
    GASOLEO_PREMIUM("Di\u00e9sel Premium", true),
    GASOLEO_B("Gas\u00f3leo B (agr\u00edcola)"),
    DIESEL_RENOVABLE("Di\u00e9sel renovable"),
    BIODIESEL("Biodi\u00e9sel"),
    GLP("GLP (Autogas)", true),
    GAS_NATURAL_COMPRIMIDO("Gas natural comprimido"),
    GAS_NATURAL_LICUADO("Gas natural licuado"),
    BIOGAS_COMPRIMIDO("Biog\u00e1s comprimido"),
    BIOGAS_LICUADO("Biog\u00e1s licuado"),
    BIOETANOL("Bioetanol"),
    HIDROGENO("Hidr\u00f3geno"),
    METANOL("Metanol"),
    AMONIACO("Amon\u00edaco"),
    ADBLUE("AdBlue")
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
    val horario: String,
    val latitud: Double?,
    val longitud: Double?,
    val precios: Map<Combustible, Double>
) {
    val abre24h: Boolean = horario.contains("24H", ignoreCase = true)

    /** Busqueda de texto libre por poblacion, provincia, rotulo, direccion o codigo postal. */
    fun coincide(texto: String): Boolean =
        localidad.contains(texto, ignoreCase = true) ||
            municipio.contains(texto, ignoreCase = true) ||
            provincia.contains(texto, ignoreCase = true) ||
            rotulo.contains(texto, ignoreCase = true) ||
            direccion.contains(texto, ignoreCase = true) ||
            codigoPostal.startsWith(texto)
}

data class ListadoGasolineras(
    val fecha: String,
    val gasolineras: List<Gasolinera>
)
