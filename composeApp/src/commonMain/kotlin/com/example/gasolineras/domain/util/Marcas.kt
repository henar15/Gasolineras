package com.example.gasolineras.domain.util

const val MARCA_OTRAS = "OTRAS"

private val MARCAS_CONOCIDAS = setOf(
    "REPSOL", "CEPSA", "MOEVE", "BP", "SHELL", "GALP", "PETRONOR", "CAMPSA",
    "PLENERGY", "BALLENOIL", "Q8", "CARREFOUR", "ALCAMPO", "EROSKI", "AVIA",
    "DISA", "ESCLATOIL", "PETROPRIX", "VALCARCE", "TAMOIL", "AGLA"
)

private val SEPARADOR = Regex("[^A-Z0-9]+")

/** Normaliza el rotulo libre del Ministerio a una marca conocida, o "OTRAS". */
fun marcaDe(rotulo: String): String =
    rotulo.uppercase().split(SEPARADOR).firstOrNull { it in MARCAS_CONOCIDAS } ?: MARCA_OTRAS
