package com.example.gasolineras.data.local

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
open class PersistentList<T>(directoryPath: String, name: String, private val serializer: KSerializer<T>) {
    private val fileRef = Path(directoryPath, name)
    private val _items = MutableStateFlow(read())
    val items: StateFlow<List<T>> = _items.asStateFlow()

    /** Vuelve a leer el fichero (lo ha podido cambiar el trabajo en segundo plano). */
    fun reload() {
        _items.value = read()
    }

    protected fun change(change: (List<T>) -> List<T>) {
        _items.update(change)
        save(_items.value)
    }

    private fun read(): List<T> = runCatching {
        if (!SystemFileSystem.exists(fileRef)) return emptyList()
        val text = SystemFileSystem.source(fileRef).buffered().use { it.readString() }
        json.decodeFromString(ListSerializer(serializer), text)
    }.getOrDefault(emptyList())

    private fun save(value: List<T>) {
        runCatching {
            SystemFileSystem.sink(fileRef).buffered().use {
                it.writeString(json.encodeToString(ListSerializer(serializer), value))
            }
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
