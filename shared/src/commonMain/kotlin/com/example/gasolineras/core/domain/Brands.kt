package com.example.gasolineras.core.domain

const val BRAND_OTHERS = "OTRAS"

private val KNOWN_BRANDS = setOf(
    "REPSOL", "CEPSA", "MOEVE", "BP", "SHELL", "GALP", "PETRONOR", "CAMPSA",
    "PLENERGY", "BALLENOIL", "Q8", "CARREFOUR", "ALCAMPO", "EROSKI", "AVIA",
    "DISA", "ESCLATOIL", "PETROPRIX", "VALCARCE", "TAMOIL", "AGLA", "PLENOIL"
)

private val SEPARATOR = Regex("[^A-Z0-9]+")

/** Normaliza el rotulo libre del Ministerio a una marca conocida, o "OTRAS". */
fun brandOf(brandLabel: String): String =
    brandLabel.uppercase().split(SEPARATOR).firstOrNull { it in KNOWN_BRANDS } ?: BRAND_OTHERS

/** Devuelve un monograma de dos letras representativo de la marca para el avatar. */
fun brandMonogram(brandLabel: String): String {
    val clean = brandLabel.trim().uppercase()
    return when {
        clean.startsWith("PLENOIL") -> "PL"
        clean.startsWith("REPSOL") -> "RP"
        clean.startsWith("CEPSA") || clean.startsWith("MOEVE") -> "CE"
        clean.startsWith("BALLENOIL") -> "BA"
        clean.startsWith("BP") -> "BP"
        clean.startsWith("SHELL") -> "SH"
        clean.startsWith("GALP") -> "GA"
        clean.startsWith("PETROPRIX") -> "PX"
        clean.length >= 2 -> clean.take(2)
        clean.length == 1 -> clean + "S"
        else -> "GS"
    }
}
