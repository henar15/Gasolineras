package com.example.gasolineras.data.remote

import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.decodificarPolilinea
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class Lugar(val nombre: String, val detalle: String, val punto: PuntoGeo)

data class RutaCalculada(val puntos: List<PuntoGeo>, val km: Double, val minutos: Double)

/**
 * Busqueda de destinos (Photon, de komoot) y calculo de rutas (OSRM). Son los servidores publicos:
 * gratis y sin clave, pero con uso razonable. Si la app crece, cambiar las URLs por una instancia
 * propia o un servicio con clave no afecta al resto del codigo.
 */
class RutasApi(private val client: HttpClient) {

    suspend fun buscarLugares(texto: String, cerca: PuntoGeo?): List<Lugar> {
        val crudo = client.get(PHOTON) {
            header(HttpHeaders.UserAgent, USER_AGENT)
            parameter("q", texto)
            parameter("limit", 6)
            // Solo Espana: es lo que cubren los precios del Ministerio.
            parameter("bbox", "-18.5,27.4,4.6,44.0")
            if (cerca != null) {
                parameter("lat", cerca.lat)
                parameter("lon", cerca.lon)
            }
        }.bodyAsText()
        return json.decodeFromString<PhotonRespuesta>(crudo).features.mapNotNull { f ->
            val c = f.geometry.coordinates
            if (c.size < 2) return@mapNotNull null
            val p = f.properties
            val nombre = p.name ?: p.street ?: return@mapNotNull null
            val detalle = listOfNotNull(p.city?.takeIf { it != nombre }, p.county?.takeIf { it != nombre }, p.state)
                .distinct()
                .joinToString(", ")
            Lugar(nombre, detalle, PuntoGeo(c[1], c[0]))
        }.distinctBy { it.nombre to it.detalle }
    }

    suspend fun ruta(origen: PuntoGeo, destino: PuntoGeo): RutaCalculada {
        val coordenadas = "${origen.lon},${origen.lat};${destino.lon},${destino.lat}"
        val crudo = client.get("$OSRM/$coordenadas") {
            header(HttpHeaders.UserAgent, USER_AGENT)
            parameter("overview", "full")
            parameter("geometries", "polyline")
        }.bodyAsText()
        val respuesta = json.decodeFromString<OsrmRespuesta>(crudo)
        val ruta = respuesta.routes.firstOrNull()
            ?: throw IllegalStateException("No hay ruta por carretera entre esos puntos")
        return RutaCalculada(decodificarPolilinea(ruta.geometry), ruta.distance / 1000.0, ruta.duration / 60.0)
    }

    private companion object {
        const val PHOTON = "https://photon.komoot.io/api/"
        const val OSRM = "https://router.project-osrm.org/route/v1/driving"
        const val USER_AGENT = "GasolinerasKMP/1.0 (com.example.gasolineras)"
        val json = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private class PhotonRespuesta(val features: List<PhotonFeature> = emptyList())

@Serializable
private class PhotonFeature(val geometry: PhotonGeometria, val properties: PhotonPropiedades)

@Serializable
private class PhotonGeometria(val coordinates: List<Double> = emptyList())

@Serializable
private class PhotonPropiedades(
    val name: String? = null,
    val street: String? = null,
    val city: String? = null,
    val county: String? = null,
    val state: String? = null
)

@Serializable
private class OsrmRespuesta(val routes: List<OsrmRuta> = emptyList())

@Serializable
private class OsrmRuta(
    val geometry: String,
    /** Metros. */
    val distance: Double,
    /** Segundos. */
    val duration: Double
)
