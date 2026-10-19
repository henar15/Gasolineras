package com.example.gasolineras.ui.list

import com.example.gasolineras.data.remote.Lugar
import com.example.gasolineras.domain.util.MARCA_OTRAS
import com.example.gasolineras.domain.util.sinTildes

/** Lo que se ofrece mientras se escribe en el buscador. */
data class Sugerencias(
    val marcas: List<String> = emptyList(),
    val gasolineras: List<ItemGasolinera> = emptyList(),
    val lugares: List<Lugar> = emptyList(),
    val buscandoLugares: Boolean = false
) {
    val vacia: Boolean get() = marcas.isEmpty() && gasolineras.isEmpty() && lugares.isEmpty() && !buscandoLugares
}

internal const val MIN_CARACTERES_SUGERENCIA = 2
/** Photon con dos letras devuelve ruido: se espera a la tercera. */
internal const val MIN_CARACTERES_LUGAR = 3

/** Marcas por prefijo y gasolineras por rótulo, dirección o localidad (sin tildes ni mayúsculas). */
internal fun sugerenciasLocales(texto: String, items: List<ItemGasolinera>, marcas: List<String>): Sugerencias {
    val q = sinTildes(texto.trim())
    if (q.length < MIN_CARACTERES_SUGERENCIA) return Sugerencias()
    // "Otras" no es una marca que alguien busque por nombre.
    val m = marcas.filter { it != MARCA_OTRAS && sinTildes(it).startsWith(q) }.take(2)
    val g = items.asSequence()
        .filter {
            val x = it.gasolinera
            sinTildes(x.rotulo).contains(q) || sinTildes(x.localidad).contains(q) || sinTildes(x.direccion).contains(q)
        }
        .sortedWith(compareBy<ItemGasolinera>({ it.distanciaKm ?: Double.MAX_VALUE }, { it.precio }))
        .take(4)
        .toList()
    return Sugerencias(marcas = m, gasolineras = g)
}
