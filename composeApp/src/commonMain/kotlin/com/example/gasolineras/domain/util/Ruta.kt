package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

data class PuntoGeo(val lat: Double, val lon: Double)

private const val KM_POR_GRADO = 111.32

/** Puntos de la ruta mas juntos que esto se descartan: no cambian el resultado y abaratan el calculo. */
private const val SEPARACION_MINIMA_KM = 0.15

/** Polilinea codificada de Google (la que devuelve OSRM con geometries=polyline, precision 5). */
fun decodificarPolilinea(codificada: String, precision: Int = 5): List<PuntoGeo> {
    val factor = 10.0.pow(precision)
    val puntos = ArrayList<PuntoGeo>()
    var i = 0
    var lat = 0
    var lon = 0
    fun siguiente(): Int {
        var resultado = 0
        var desplazamiento = 0
        var b: Int
        do {
            b = codificada[i++].code - 63
            resultado = resultado or ((b and 0x1f) shl desplazamiento)
            desplazamiento += 5
        } while (b >= 0x20)
        return if (resultado and 1 != 0) (resultado shr 1).inv() else resultado shr 1
    }
    while (i < codificada.length) {
        lat += siguiente()
        lon += siguiente()
        puntos.add(PuntoGeo(lat / factor, lon / factor))
    }
    return puntos
}

/** Donde cae una coordenada respecto a la ruta. */
data class Proyeccion(
    /** Kilometro de la ruta (desde la salida) mas cercano al punto. */
    val kmRuta: Double,
    /** Distancia en linea recta del punto a la ruta. */
    val desvioKm: Double
)

/** Ruta como polilinea con los kilometros acumulados en cada vertice. */
class RutaGeo(original: List<PuntoGeo>) {
    val puntos: List<PuntoGeo> = simplificar(original)
    private val acumulado = DoubleArray(puntos.size)
    val kmTotal: Double

    init {
        for (i in 1 until puntos.size) {
            val a = puntos[i - 1]
            val b = puntos[i]
            acumulado[i] = acumulado[i - 1] + distanciaKm(a.lat, a.lon, b.lat, b.lon)
        }
        kmTotal = acumulado.lastOrNull() ?: 0.0
    }

    /** Punto de la ruta en el kilometro [km] (para muestrear o pintar). */
    fun puntoEnKm(km: Double): PuntoGeo {
        if (puntos.isEmpty()) error("Ruta vacia")
        val objetivo = km.coerceIn(0.0, kmTotal)
        var i = 1
        while (i < puntos.size && acumulado[i] < objetivo) i++
        if (i >= puntos.size) return puntos.last()
        val tramo = acumulado[i] - acumulado[i - 1]
        val t = if (tramo > 0) (objetivo - acumulado[i - 1]) / tramo else 0.0
        val a = puntos[i - 1]
        val b = puntos[i]
        return PuntoGeo(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
    }

    /**
     * Proyecta el punto sobre el segmento mas cercano (aproximacion plana local, sobrada para
     * distancias de pocos km). null si queda a mas de [maxDesvioKm] de toda la ruta.
     */
    fun proyectar(lat: Double, lon: Double, maxDesvioKm: Double): Proyeccion? {
        var mejor: Proyeccion? = null
        val margenGrados = maxDesvioKm / KM_POR_GRADO
        for (i in 1 until puntos.size) {
            val a = puntos[i - 1]
            val b = puntos[i]
            // Descarte rapido: el punto queda fuera de la caja del segmento ampliada con el margen.
            if (lat < minOf(a.lat, b.lat) - margenGrados || lat > maxOf(a.lat, b.lat) + margenGrados) continue
            val margenLon = margenGrados / cos(a.lat * PI / 180.0)
            if (lon < minOf(a.lon, b.lon) - margenLon || lon > maxOf(a.lon, b.lon) + margenLon) continue

            val escalaLon = cos(a.lat * PI / 180.0) * KM_POR_GRADO
            val bx = (b.lon - a.lon) * escalaLon
            val by = (b.lat - a.lat) * KM_POR_GRADO
            val px = (lon - a.lon) * escalaLon
            val py = (lat - a.lat) * KM_POR_GRADO
            val largo2 = bx * bx + by * by
            val t = if (largo2 > 0) ((px * bx + py * by) / largo2).coerceIn(0.0, 1.0) else 0.0
            val dx = px - t * bx
            val dy = py - t * by
            val desvio = sqrt(dx * dx + dy * dy)
            if (desvio <= maxDesvioKm && (mejor == null || desvio < mejor.desvioKm)) {
                val km = acumulado[i - 1] + t * (acumulado[i] - acumulado[i - 1])
                mejor = Proyeccion(km, desvio)
            }
        }
        return mejor
    }

    private companion object {
        fun simplificar(puntos: List<PuntoGeo>): List<PuntoGeo> {
            if (puntos.size <= 2) return puntos
            val resultado = ArrayList<PuntoGeo>(puntos.size / 2)
            resultado.add(puntos.first())
            for (i in 1 until puntos.lastIndex) {
                val ultimo = resultado.last()
                val p = puntos[i]
                if (distanciaKm(ultimo.lat, ultimo.lon, p.lat, p.lon) >= SEPARACION_MINIMA_KM) resultado.add(p)
            }
            resultado.add(puntos.last())
            return resultado
        }
    }
}

data class GasolineraEnRuta(
    val gasolinera: Gasolinera,
    val precio: Double,
    val kmRuta: Double,
    val desvioKm: Double
)

/** Gasolineras con [combustible] a menos de [maxDesvioKm] de la ruta, ordenadas por km de la ruta. */
fun estacionesEnRuta(
    ruta: RutaGeo,
    gasolineras: List<Gasolinera>,
    combustible: Combustible,
    maxDesvioKm: Double
): List<GasolineraEnRuta> = gasolineras.mapNotNull { g ->
    val precio = g.precios[combustible] ?: return@mapNotNull null
    val lat = g.latitud ?: return@mapNotNull null
    val lon = g.longitud ?: return@mapNotNull null
    ruta.proyectar(lat, lon, maxDesvioKm)?.let { GasolineraEnRuta(g, precio, it.kmRuta, it.desvioKm) }
}.sortedBy { it.kmRuta }

/**
 * Provincias que hay que descargar para cubrir la ruta: se muestrea cada 10 km y se juntan las que
 * tocan un circulo un poco mayor que el pasillo de busqueda.
 */
fun provinciasEnRuta(ruta: RutaGeo, margenKm: Double): Set<String> {
    if (ruta.puntos.isEmpty()) return emptySet()
    val ids = mutableSetOf<String>()
    var km = 0.0
    while (km <= ruta.kmTotal) {
        val p = ruta.puntoEnKm(km)
        ids += provinciasEnRadio(p.lat, p.lon, margenKm + 6.0)
        km += 10.0
    }
    val fin = ruta.puntos.last()
    ids += provinciasEnRadio(fin.lat, fin.lon, margenKm + 6.0)
    return ids
}

/** Tramo de la ruta sin ninguna gasolinera del combustible. [desde]/[hasta] null = salida/destino. */
data class TramoSinEstacion(
    val desdeKm: Double,
    val hastaKm: Double,
    val desde: GasolineraEnRuta?,
    val hasta: GasolineraEnRuta?
) {
    val km: Double get() = hastaKm - desdeKm
}

/** Huecos entre gasolineras consecutivas (incluidos salida -> primera y ultima -> destino). */
fun tramosSinEstacion(enRuta: List<GasolineraEnRuta>, kmTotal: Double): List<TramoSinEstacion> {
    val ordenadas = enRuta.sortedBy { it.kmRuta }
    if (ordenadas.isEmpty()) return listOf(TramoSinEstacion(0.0, kmTotal, null, null))
    val tramos = ArrayList<TramoSinEstacion>(ordenadas.size + 1)
    tramos.add(TramoSinEstacion(0.0, ordenadas.first().kmRuta, null, ordenadas.first()))
    for (i in 1 until ordenadas.size) {
        tramos.add(
            TramoSinEstacion(ordenadas[i - 1].kmRuta, ordenadas[i].kmRuta, ordenadas[i - 1], ordenadas[i])
        )
    }
    tramos.add(TramoSinEstacion(ordenadas.last().kmRuta, kmTotal, ordenadas.last(), null))
    return tramos
}
