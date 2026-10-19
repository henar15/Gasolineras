package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Favorita
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.Repostaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Lista guardada como JSON en la carpeta de ajustes (sobrevive a "borrar cache"). Se lee una vez al
 * crearla y cada cambio se escribe entero: son decenas de elementos, no compensa una base de datos.
 */
open class ListaPersistente<T>(directorio: String, nombre: String, private val serializer: KSerializer<T>) {
    private val fichero = Path(directorio, nombre)
    private val _items = MutableStateFlow(leer())
    val items: StateFlow<List<T>> = _items.asStateFlow()

    /** Vuelve a leer el fichero (lo ha podido cambiar el trabajo en segundo plano). */
    fun recargar() {
        _items.value = leer()
    }

    protected fun cambiar(cambio: (List<T>) -> List<T>) {
        _items.update(cambio)
        guardar(_items.value)
    }

    private fun leer(): List<T> = runCatching {
        if (!SystemFileSystem.exists(fichero)) return emptyList()
        val texto = SystemFileSystem.source(fichero).buffered().use { it.readString() }
        json.decodeFromString(ListSerializer(serializer), texto)
    }.getOrDefault(emptyList())

    private fun guardar(valor: List<T>) {
        runCatching {
            SystemFileSystem.sink(fichero).buffered().use {
                it.writeString(json.encodeToString(ListSerializer(serializer), valor))
            }
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

class RepostajesRepositorio(directorio: String) :
    ListaPersistente<Repostaje>(directorio, "repostajes.json", Repostaje.serializer()) {

    fun anadir(repostaje: Repostaje) = cambiar { (it + repostaje).sortedByDescending { r -> r.fechaMs } }

    fun borrar(id: Long) = cambiar { lista -> lista.filterNot { it.id == id } }
}

class FavoritasRepositorio(directorio: String) :
    ListaPersistente<Favorita>(directorio, "favoritas.json", Favorita.serializer()) {

    fun alternar(gasolinera: Gasolinera, combustible: Combustible) = cambiar { lista ->
        if (lista.any { it.id == gasolinera.id }) {
            lista.filterNot { it.id == gasolinera.id }
        } else {
            lista + Favorita(
                id = gasolinera.id,
                nombre = gasolinera.rotulo.ifBlank { "Gasolinera" },
                localidad = gasolinera.localidad,
                idProvincia = gasolinera.idProvincia,
                combustible = combustible
            )
        }
    }

    fun quitar(id: String) = cambiar { lista -> lista.filterNot { it.id == id } }

    fun actualizar(favorita: Favorita) = cambiar { lista ->
        lista.map { if (it.id == favorita.id) favorita else it }
    }
}
