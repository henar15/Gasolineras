package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Gasolinera
import kotlin.math.max

/** Una gasolinera candidata para repostar un combustible concreto. */
data class OpcionRepostaje(
    val gasolinera: Gasolinera,
    val precio: Double,
    /** null si no se conoce la ubicacion. */
    val distanciaKm: Double?
)

/**
 * La que sale mas barata llenando [litros] y contando el desvio de ida y vuelta, igual que el orden
 * "Equilibrada" de la lista. Una gasolinera barata a 20 km puede no compensar frente a una cercana.
 */
fun mejorOpcion(opciones: List<OpcionRepostaje>, litros: Double, consumoL100: Double): OpcionRepostaje? =
    opciones.minByOrNull { costeLlenado(it, litros, consumoL100) }

fun costeLlenado(opcion: OpcionRepostaje, litros: Double, consumoL100: Double): Double =
    opcion.precio * (litros + consumoL100 / 100.0 * 2 * (opcion.distanciaKm ?: 0.0))

data class ComparativaBifuel(
    /** Euros cada 100 km, incluido el desvio para repostar repartido entre lo que dura el deposito. */
    val costePrincipal100: Double,
    val costeGlp100: Double,
    /** Positivo = el modo GLP sale mas barato. */
    val ahorro100: Double,
    /** Ahorro respecto a ir solo con el combustible principal, de 0 a 1 (negativo si el GLP sale mas caro). */
    val ahorroRelativo: Double,
    /** Por encima de este precio del GLP deja de compensar (con el precio de hoy del principal). */
    val precioGlpLimite: Double,
    val kmTrayecto: Double,
    val costeTrayectoPrincipal: Double,
    val costeTrayectoGlp: Double
) {
    val conviene: CombustibleBifuel get() = if (ahorro100 > 0) CombustibleBifuel.GLP else CombustibleBifuel.PRINCIPAL
    val ahorroTrayecto: Double get() = costeTrayectoPrincipal - costeTrayectoGlp
}

/** PRINCIPAL = gasolina o gasoleo (segun el coche). */
enum class CombustibleBifuel { PRINCIPAL, GLP }

/**
 * Compara ir solo con el combustible principal o en modo GLP. El desvio hasta cada gasolinera (ida y
 * vuelta) se reparte entre los km que da el deposito: una GLP lejana penaliza, pero poco si el
 * deposito da para 500 km.
 *
 * Gasolina bifuel: en modo GLP el motor va solo con GLP ([consumoPrincipalEnModoGlp] = 0).
 * Diesel dual-fuel: el GLP sustituye solo una parte del gasoleo, asi que el modo GLP cuesta
 * [consumoGlp] litros de GLP mas [consumoPrincipalEnModoGlp] litros de gasoleo cada 100 km.
 */
fun compararBifuel(
    precioPrincipal: Double,
    consumoPrincipal: Double,
    distanciaPrincipalKm: Double,
    autonomiaPrincipalKm: Double,
    precioGlp: Double,
    consumoGlp: Double,
    distanciaGlpKm: Double,
    autonomiaGlpKm: Double,
    kmTrayecto: Double,
    consumoPrincipalEnModoGlp: Double = 0.0
): ComparativaBifuel {
    fun coste100(porKm: Double, distancia: Double, autonomia: Double): Double =
        porKm * 100.0 + porKm * distancia * 2 / max(autonomia, 1.0) * 100.0

    val principal = coste100(precioPrincipal * consumoPrincipal / 100.0, distanciaPrincipalKm, autonomiaPrincipalKm)
    val porKmModoGlp = (precioGlp * consumoGlp + precioPrincipal * consumoPrincipalEnModoGlp) / 100.0
    val glp = coste100(porKmModoGlp, distanciaGlpKm, autonomiaGlpKm)
    // Precio del GLP con el que ambos modos cuestan lo mismo (sin desvios, que dependen del lugar): el
    // GLP tiene que pagar el combustible principal que ahorra.
    val limite = precioPrincipal * (consumoPrincipal - consumoPrincipalEnModoGlp) / consumoGlp
    return ComparativaBifuel(
        costePrincipal100 = principal,
        costeGlp100 = glp,
        ahorro100 = principal - glp,
        ahorroRelativo = if (principal > 0) (principal - glp) / principal else 0.0,
        precioGlpLimite = limite,
        kmTrayecto = kmTrayecto,
        costeTrayectoPrincipal = principal * kmTrayecto / 100.0,
        costeTrayectoGlp = glp * kmTrayecto / 100.0
    )
}
