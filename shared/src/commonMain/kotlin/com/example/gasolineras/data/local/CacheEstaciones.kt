package com.example.gasolineras.data.local

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.readString
import kotlinx.io.writeString

class CacheEntry(val data: ByteArray, val savedAtMs: Long)

/**
 * Guarda en disco listados ya procesados (binario compacto, ver CacheCodec), uno por [clave]
 * ("todas", "prov-05"...), para pintar la lista al instante mientras se refresca de la red.
 */
class StationCache(private val directoryPath: String, private val nowMs: () -> Long) {

    // Version en el nombre: si cambia el formato, la cache vieja simplemente se ignora.
    private fun data(key: String) = Path(directoryPath, "$key-v3.pb")
    private fun brand(key: String) = Path(directoryPath, "$key-v3.ts")

    fun read(key: String): CacheEntry? = runCatching {
        val data = data(key)
        val brand = brand(key)
        if (!SystemFileSystem.exists(data) || !SystemFileSystem.exists(brand)) return null
        val bytes = SystemFileSystem.source(data).buffered().use { it.readByteArray() }
        val ts = SystemFileSystem.source(brand).buffered().use { it.readString() }.trim().toLong()
        CacheEntry(bytes, ts)
    }.getOrNull()

    fun save(key: String, bytes: ByteArray) {
        val brand = brand(key)
        // La marca se escribe despues: si se corta a mitad, la entrada queda incompleta y se ignora.
        SystemFileSystem.delete(brand, mustExist = false)
        SystemFileSystem.sink(data(key)).buffered().use { it.write(bytes) }
        SystemFileSystem.sink(brand).buffered().use { it.writeString(nowMs().toString()) }
    }

    fun expired(entry: CacheEntry): Boolean = nowMs() - entry.savedAtMs > TTL_MS

    companion object {
        /** El Ministerio actualiza los precios cada ~30 min. */
        const val TTL_MS = 30 * 60 * 1000L
    }
}
