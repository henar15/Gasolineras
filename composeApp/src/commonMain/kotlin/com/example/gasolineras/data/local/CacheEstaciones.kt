package com.example.gasolineras.data.local

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.readString
import kotlinx.io.writeString

class EntradaCache(val datos: ByteArray, val guardadoEnMs: Long)

/**
 * Guarda en disco el ultimo listado ya procesado (binario compacto, ver CacheCodec), para pintar
 * la lista al instante en las siguientes aperturas mientras se refresca de la red.
 */
class CacheEstaciones(directorio: String, private val ahoraMs: () -> Long) {
    // Version en el nombre: si cambia el formato, la cache vieja simplemente se ignora.
    private val datos = Path(directorio, "estaciones-v1.pb")
    private val marca = Path(directorio, "estaciones-v1.ts")

    fun leer(): EntradaCache? = runCatching {
        if (!SystemFileSystem.exists(datos) || !SystemFileSystem.exists(marca)) return null
        val bytes = SystemFileSystem.source(datos).buffered().use { it.readByteArray() }
        val ts = SystemFileSystem.source(marca).buffered().use { it.readString() }.trim().toLong()
        EntradaCache(bytes, ts)
    }.getOrNull()

    fun guardar(bytes: ByteArray) {
        // La marca se escribe despues: si se corta a mitad, la entrada queda incompleta y se ignora.
        SystemFileSystem.delete(marca, mustExist = false)
        SystemFileSystem.sink(datos).buffered().use { it.write(bytes) }
        SystemFileSystem.sink(marca).buffered().use { it.writeString(ahoraMs().toString()) }
    }

    fun caducada(entrada: EntradaCache): Boolean = ahoraMs() - entrada.guardadoEnMs > TTL_MS

    companion object {
        /** El Ministerio actualiza los precios cada ~30 min. */
        const val TTL_MS = 30 * 60 * 1000L
    }
}
