package com.example.gasolineras.data.local

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

data class EntradaCache(val json: String, val guardadoEnMs: Long)

/**
 * Guarda en disco la ultima respuesta completa del Ministerio (JSON crudo, ~12 MB).
 * Permite pintar la lista al instante en las siguientes aperturas mientras se refresca.
 */
class CacheEstaciones(directorio: String, private val ahoraMs: () -> Long) {
    private val datos = Path(directorio, "estaciones.json")
    private val marca = Path(directorio, "estaciones.ts")

    fun leer(): EntradaCache? = runCatching {
        if (!SystemFileSystem.exists(datos) || !SystemFileSystem.exists(marca)) return null
        val json = SystemFileSystem.source(datos).buffered().use { it.readString() }
        val ts = SystemFileSystem.source(marca).buffered().use { it.readString() }.trim().toLong()
        EntradaCache(json, ts)
    }.getOrNull()

    fun guardar(json: String) {
        // La marca se escribe despues: si se corta a mitad, la entrada queda incompleta y se ignora.
        SystemFileSystem.delete(marca, mustExist = false)
        SystemFileSystem.sink(datos).buffered().use { it.writeString(json) }
        SystemFileSystem.sink(marca).buffered().use { it.writeString(ahoraMs().toString()) }
    }

    fun caducada(entrada: EntradaCache): Boolean = ahoraMs() - entrada.guardadoEnMs > TTL_MS

    companion object {
        /** El Ministerio actualiza los precios cada ~30 min. */
        const val TTL_MS = 30 * 60 * 1000L
    }
}
