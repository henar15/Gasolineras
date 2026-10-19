package com.example.gasolineras.domain.util

const val MARCA_OTRAS = "OTRAS"

private val MARCAS_CONOCIDAS = setOf(
    "REPSOL", "CEPSA", "MOEVE", "BP", "SHELL", "GALP", "PETRONOR", "CAMPSA",
    "PLENERGY", "BALLENOIL", "Q8", "CARREFOUR", "ALCAMPO", "EROSKI", "AVIA",
    "DISA", "ESCLATOIL", "PETROPRIX", "VALCARCE", "TAMOIL", "AGLA", "PLENOIL"
)

private val SEPARADOR = Regex("[^A-Z0-9]+")

/** Normaliza el rotulo libre del Ministerio a una marca conocida, o "OTRAS". */
fun marcaDe(rotulo: String): String =
    rotulo.uppercase().split(SEPARADOR).firstOrNull { it in MARCAS_CONOCIDAS } ?: MARCA_OTRAS

/** Devuelve un monograma de dos letras representativo de la marca para el avatar. */
fun monogramaMarca(rotulo: String): String {
    val limpio = rotulo.trim().uppercase()
    return when {
        limpio.startsWith("PLENOIL") -> "PL"
        limpio.startsWith("REPSOL") -> "RP"
        limpio.startsWith("CEPSA") || limpio.startsWith("MOEVE") -> "CE"
        limpio.startsWith("BALLENOIL") -> "BA"
        limpio.startsWith("BP") -> "BP"
        limpio.startsWith("SHELL") -> "SH"
        limpio.startsWith("GALP") -> "GA"
        limpio.startsWith("PETROPRIX") -> "PX"
        limpio.length >= 2 -> limpio.take(2)
        limpio.length == 1 -> limpio + "S"
        else -> "GS"
    }
}
