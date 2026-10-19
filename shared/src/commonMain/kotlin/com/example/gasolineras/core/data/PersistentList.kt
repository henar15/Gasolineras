package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.ReloadableList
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
 * List stored as JSON in the settings folder (survives "clear cache"). It is read once when created and every change
 * is written whole: they are dozens of items, a database is not worth it.
 */
open class PersistentList<T>(
    directoryPath: String,
    name: String,
    private val serializer: KSerializer<T>
) : ReloadableList<T> {
    private val fileRef = Path(directoryPath, name)
    private val _items = MutableStateFlow(read())
    override val items: StateFlow<List<T>> = _items.asStateFlow()

    /** Reads the file again (it may have been changed by the background job). */
    override fun reload() {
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
