package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.LONGITUD_MAX_NOMBRE_PERFIL
import com.example.gasolineras.domain.model.NOMBRE_PERFIL_INICIAL
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.Perfiles
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.TipoVehiculo
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.model.perfilInicial
import com.example.gasolineras.ui.list.Orden
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import com.example.gasolineras.platform.moverReemplazando
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.random.Random
import kotlin.time.Clock

/**
 * Perfiles de coche en perfiles.json (carpeta de ajustes: sobrevive a "borrar caché").
 * La primera vez migra el coche que había en Ajustes.
 *
 * Escritura atómica: se escribe perfiles.json.tmp y se mueve encima con [moverReemplazando] (Android:
 * rename(2) vía File.renameTo, que también funciona en API 24-25; iOS: rename(2) de kotlinx-io). Si
 * falla, el fichero anterior queda intacto.
 *
 * Lectura tolerante: claves desconocidas se ignoran, enums desconocidos con valor por defecto se
 * corrigen, y un perfil que no se puede leer (p. ej. un combustible que esta versión no conoce) se
 * descarta sin tirar los demás. Si no queda ninguno, el fichero se aparta como
 * perfiles.json.corrupto-<epochMs> y se empieza de cero.
 */
class PerfilesRepositorio(
    directorio: String,
    cocheHeredado: Vehiculo,
    private val nuevoId: () -> String = { Random.nextLong().toULong().toString(36) },
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    private val dir = Path(directorio)
    private val fichero = Path(directorio, "perfiles.json")
    private val temporal = Path(directorio, "perfiles.json.tmp")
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
            val leido = runCatching { decodificar(SystemFileSystem.source(fichero).buffered().use { it.readString() }) }.getOrNull()
            if (leido != null && leido.lista.isNotEmpty()) {
                val valido = if (leido.lista.any { it.id == leido.activoId }) leido else leido.copy(activoId = leido.lista.first().id)
                return migrar(valido)
            }
            // Corrupto o vacío: se aparta (no se pierde en silencio, ni pisa uno apartado antes) y se empieza de cero.
            runCatching { moverReemplazando(fichero.toString(), Path(dir, "perfiles.json.corrupto-${ahoraMs()}").toString()) }
        }
        val inicial = perfilInicial(heredado, nuevoId())
        return Perfiles(listOf(inicial), inicial.id, VERSION_ACTUAL).also { guardar(it) }
    }

    /** v1 -> v2: "Barata" era el orden por defecto y pasa a serlo "Mejor"; quien lo tenia sin elegir lo recibe. */
    private fun migrar(leido: Perfiles): Perfiles {
        if (leido.version >= VERSION_ACTUAL) return leido
        val migrado = leido.copy(
            lista = leido.lista.map {
                if (it.busqueda.orden == Orden.PRECIO) it.copy(busqueda = it.busqueda.copy(orden = Orden.MEJOR)) else it
            },
            version = VERSION_ACTUAL
        )
        guardar(migrado)
        return migrado
    }

    private fun guardar(valor: Perfiles) {
        runCatching {
            SystemFileSystem.sink(temporal).buffered().use { it.writeString(json.encodeToString(Perfiles.serializer(), valor)) }
            moverReemplazando(temporal.toString(), fichero.toString())
        }
    }

    private companion object {
        const val VERSION_ACTUAL = 2

        /** encodeDefaults: lo guardado no cambia si mañana cambian los valores por defecto del código. */
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }

        /** Perfil a perfil: uno ilegible se descarta. Sin lista o sin ninguno legible, Perfiles vacío. */
        fun decodificar(texto: String): Perfiles {
            val raiz = json.parseToJsonElement(texto).jsonObject
            val lista = (raiz["lista"] as? JsonArray).orEmpty().mapNotNull { elemento ->
                runCatching { json.decodeFromJsonElement(PerfilCoche.serializer(), elemento) }.getOrNull()
            }
            val activoId = (raiz["activoId"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
            val version = (raiz["version"] as? JsonPrimitive)?.intOrNull ?: 1
            return Perfiles(lista, activoId, version)
        }
    }
}
