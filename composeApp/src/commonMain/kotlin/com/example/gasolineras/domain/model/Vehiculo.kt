package com.example.gasolineras.domain.model

/** Datos del coche del usuario: el ahorro por deposito y el orden "Equilibrada" dependen de ellos. */
data class Vehiculo(
    val litrosDeposito: Int = 50,
    val consumoL100: Double = 6.0
) {
    /** Litros que cuesta desviarse 1 km (ida y vuelta). */
    val litrosPorKmIdaVuelta: Double get() = consumoL100 / 100.0 * 2

    companion object {
        val RANGO_DEPOSITO = 20..90
        val RANGO_CONSUMO = 3.0..12.0
    }
}
