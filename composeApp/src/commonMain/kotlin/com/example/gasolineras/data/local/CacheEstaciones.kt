package com.example.gasolineras.data.local

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.readString
import kotlinx.io.writeString

class EntradaCache(val datos: ByteArray, val guardadoEnMs: Long)

/**
 * Guarda en disco listados ya procesados (binario compacto, ver CacheCodec), uno por [clave]
 * ("todas", "prov-05"...), para pintar la lista al instante mientras se refresca de la red.
 */
class CacheEstaciones(private val directorio: String, private val ahoraMs: () -> Long) {

    // Version en el nombre: si cambia el formato, la cache vieja simplemente se ignora.
    private fun datos(clave: String) = Path(directorio, "$clave-v2.pb")
    private fun marca(clave: String) = Path(directorio, "$clave-v2.ts")

    fun leer(clave: String): EntradaCache? = runCatching {
        val datos = datos(clave)
        val marca = marca(clave)
        if (!SystemFileSystem.exists(datos) || !SystemFileSystem.exists(marca)) return null
        val bytes = SystemFileSystem.source(datos).buffered().use { it.readByteArray() }
        val ts = SystemFileSystem.source(marca).buffered().use { it.readString() }.trim().toLong()
        EntradaCache(bytes, ts)
    }.getOrNull()

    fun guardar(clave: String, bytes: ByteArray) {
        val marca = marca(clave)
        // La marca se escribe despues: si se corta a mitad, la entrada queda incompleta y se ignora.
        SystemFileSystem.delete(marca, mustExist = false)
        SystemFileSystem.sink(datos(clave)).buffered().use { it.write(bytes) }
        SystemFileSystem.sink(marca).buffered().use { it.writeString(ahoraMs().toString()) }
    }

    fun caducada(entrada: EntradaCache): Boolean = ahoraMs() - entrada.guardadoEnMs > TTL_MS

    companion object {
        /** El Ministerio actualiza los precios cada ~30 min. */
        const val TTL_MS = 30 * 60 * 1000L
    }
}
