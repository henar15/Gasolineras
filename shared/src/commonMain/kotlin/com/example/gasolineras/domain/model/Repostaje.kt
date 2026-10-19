package com.example.gasolineras.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Repostaje(
    val id: Long,
    val fechaMs: Long,
    val combustible: Combustible,
    val litros: Double,
    val precioLitro: Double,
    /** Lectura del cuentakilometros; sin ella el repostaje cuenta para el gasto pero no para el consumo. */
    val kmCuentakilometros: Int? = null,
    /** Deposito lleno: el consumo real se calcula entre dos llenados completos. */
    val lleno: Boolean = true,
    val gasolinera: String? = null
) {
    val importe: Double get() = litros * precioLitro
}

/** Gasolinera seguida por el usuario, con aviso opcional cuando [combustible] baja de [umbral]. */
@Serializable
data class Favorita(
    val id: String,
    val nombre: String,
    val localidad: String,
    /** Para descargar solo su provincia al comprobar precios en segundo plano. */
    val idProvincia: String,
    val combustible: Combustible,
    val umbral: Double? = null,
    /** Ya se aviso de esta bajada; se rearma cuando el precio vuelve a superar el umbral. */
    val avisada: Boolean = false
)
