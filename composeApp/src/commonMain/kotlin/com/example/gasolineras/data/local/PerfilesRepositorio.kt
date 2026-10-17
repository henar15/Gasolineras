package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.LONGITUD_MAX_NOMBRE_PERFIL
import com.example.gasolineras.domain.model.NOMBRE_PERFIL_INICIAL
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.Perfiles
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.TipoVehiculo
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.model.perfilInicial
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * Perfiles de coche en perfiles.json (carpeta de ajustes: sobrevive a "borrar caché").
 * La primera vez migra el coche que había en Ajustes. Escritura atómica (tmp + atomicMove).
 *
 * En kotlinx-io 0.9.1 `atomicMove` sobrescribe el destino si existe (JVM: ATOMIC_MOVE + REPLACE_EXISTING;
 * Apple/nativo: rename(2)), así que no hace falta borrar antes. Si falla, el fichero anterior queda intacto.
 */
class PerfilesRepositorio(
    directorio: String,
    cocheHeredado: Vehiculo,
    private val nuevoId: () -> String = { Random.nextLong().toULong().toString(36) }
) {
    private val fichero = Path(directorio, "perfiles.json")
    private val temporal = Path(directorio, "perfiles.json.tmp")
    private val corrupto = Path(directorio, "perfiles.json.corrupto")
    private val _perfiles = MutableStateFlow(leerOMigrar(cocheHeredado))
    val perfiles: StateFlow<Perfiles> = _perfiles.asStateFlow()

    fun activar(id: String) = cambiar { if (it.lista.any { p -> p.id == id }) it.copy(activoId = id) else it }

    fun crear(nombre: String, tipo: TipoVehiculo, vehiculo: Vehiculo, busqueda: PreferenciasBusqueda): String {
        val id = nuevoId()
        cambiar { it.copy(lista = it.lista + PerfilCoche(id, limpiar(nombre), tipo, vehiculo, busqueda)) }
        return id
    }

    fun actualizar(perfil: PerfilCoche) = cambiar { ps ->
        ps.copy(lista = ps.lista.map { if (it.id == perfil.id) perfil.copy(nombre = limpiar(perfil.nombre)) else it })
    }

    /** false si es el último (siempre tiene que quedar uno). */
    fun borrar(id: String): Boolean {
        val ps = _perfiles.value
        if (ps.lista.size <= 1 || ps.lista.none { it.id == id }) return false
        cambiar {
            val resto = it.lista.filterNot { p -> p.id == id }
            it.copy(lista = resto, activoId = if (it.activoId == id) resto.first().id else it.activoId)
        }
        return true
    }

    private fun limpiar(nombre: String) =
        nombre.trim().take(LONGITUD_MAX_NOMBRE_PERFIL).ifBlank { NOMBRE_PERFIL_INICIAL }

    private fun cambiar(cambio: (Perfiles) -> Perfiles) {
        _perfiles.update(cambio)
        guardar(_perfiles.value)
    }

    private fun leerOMigrar(heredado: Vehiculo): Perfiles {
        if (SystemFileSystem.exists(fichero)) {
            val leido = runCatching {
                json.decodeFromString(Perfiles.serializer(), SystemFileSystem.source(fichero).buffered().use { it.readString() })
            }.getOrNull()
            if (leido != null && leido.lista.isNotEmpty()) {
                return if (leido.lista.any { it.id == leido.activoId }) leido else leido.copy(activoId = leido.lista.first().id)
            }
            // Corrupto o vacío: se aparta (no se pierde en silencio) y se empieza de cero.
            runCatching { SystemFileSystem.atomicMove(fichero, corrupto) }
        }
        val inicial = perfilInicial(heredado, nuevoId())
        return Perfiles(listOf(inicial), inicial.id).also { guardar(it) }
    }

    private fun guardar(valor: Perfiles) {
        runCatching {
            SystemFileSystem.sink(temporal).buffered().use { it.writeString(json.encodeToString(Perfiles.serializer(), valor)) }
            SystemFileSystem.atomicMove(temporal, fichero)
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
