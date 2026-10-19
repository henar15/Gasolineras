package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.distanciaKm

/** A partir de esta distancia entre el centro actual y la cámara se ofrece "Buscar en esta zona". */
internal const val UMBRAL_ZONA_NUEVA_KM = 2.0

/** Centro de la búsqueda: la zona elegida en el mapa o, si no hay, la ubicación del usuario. */
internal fun centroEfectivo(u: EstadoUbicacion, zona: PuntoGeo?): EstadoUbicacion =
    zona?.let { EstadoUbicacion.Disponible(it.lat, it.lon) } ?: u

internal fun esZonaNueva(centroActual: EstadoUbicacion, camara: PuntoGeo): Boolean {
    val c = centroActual as? EstadoUbicacion.Disponible ?: return true
    return distanciaKm(c.latitud, c.longitud, camara.lat, camara.lon) > UMBRAL_ZONA_NUEVA_KM
}
