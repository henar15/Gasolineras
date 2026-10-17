package com.example.gasolineras.domain.model

import com.example.gasolineras.ui.list.Filtros
import com.example.gasolineras.ui.list.Orden
import com.example.gasolineras.ui.list.RADIO_POR_DEFECTO_KM
import kotlinx.serialization.Serializable

@Serializable
enum class TipoVehiculo { COCHE, MOTO, FURGONETA }

/** Con lo que arranca Explorar al cargar el perfil. */
@Serializable
data class PreferenciasBusqueda(
    val combustible: Combustible,
    val orden: Orden = Orden.MEJOR,
    val radioKm: Int? = RADIO_POR_DEFECTO_KM,
    /** Vacío = todas las marcas. */
    val marcas: Set<String> = emptySet()
)

@Serializable
data class PerfilCoche(
    val id: String,
    val nombre: String,
    val tipo: TipoVehiculo = TipoVehiculo.COCHE,
    val vehiculo: Vehiculo,
    val busqueda: PreferenciasBusqueda
)

/** [version]: esquema del fichero (1 = anterior al orden Mejor; los ficheros antiguos no lo tienen). Siempre al menos un perfil; [activoId] existe en [lista] (lo garantiza el repositorio). */
@Serializable
data class Perfiles(val lista: List<PerfilCoche>, val activoId: String, val version: Int = 1) {
    val activo: PerfilCoche get() = lista.firstOrNull { it.id == activoId } ?: lista.first()
}

const val NOMBRE_PERFIL_INICIAL = "Mi coche"
const val LONGITUD_MAX_NOMBRE_PERFIL = 24

/** Tiempo fuera de la app a partir del cual se vuelve al perfil (un cambio de app rápido no cuenta). */
const val UMBRAL_VUELTA_PERFIL_MS = 5 * 60_000L

/** Lo que cuenta como "cambio respecto al perfil": combustible, orden, radio y marcas. Texto, precio máximo y 24 h son exploración temporal. */
fun estaModificado(perfil: PerfilCoche, filtros: Filtros): Boolean = preferenciasDe(filtros) != perfil.busqueda

fun preferenciasDe(filtros: Filtros): PreferenciasBusqueda =
    PreferenciasBusqueda(filtros.combustible, filtros.orden, filtros.radioKm, filtros.marcas)

fun perfilInicial(vehiculo: Vehiculo, id: String): PerfilCoche =
    PerfilCoche(id, NOMBRE_PERFIL_INICIAL, TipoVehiculo.COCHE, vehiculo, PreferenciasBusqueda(vehiculo.combustibleBase))

fun debeVolverAlPerfil(salidaMs: Long?, ahoraMs: Long): Boolean =
    salidaMs != null && ahoraMs - salidaMs >= UMBRAL_VUELTA_PERFIL_MS
