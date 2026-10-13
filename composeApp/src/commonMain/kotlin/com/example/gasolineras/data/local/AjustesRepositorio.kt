package com.example.gasolineras.data.local

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

enum class ModoTema { SISTEMA, CLARO, OSCURO }

data class Ajustes(
    val modoTema: ModoTema = ModoTema.SISTEMA,
    /** Esquema de mas contraste y superficies opacas en vez de "cristal". */
    val altoContraste: Boolean = false
)

/** Dos claves en un fichero de texto "clave=valor": no compensa una libreria para esto. */
class AjustesRepositorio(directorio: String) {
    private val fichero = Path(directorio, "ajustes.txt")

    fun leer(): Ajustes = runCatching {
        if (!SystemFileSystem.exists(fichero)) return Ajustes()
        val valores = SystemFileSystem.source(fichero).buffered().use { it.readString() }
            .lines()
            .mapNotNull { linea -> linea.split('=', limit = 2).takeIf { it.size == 2 } }
            .associate { (k, v) -> k.trim() to v.trim() }
        Ajustes(
            modoTema = ModoTema.entries.firstOrNull { it.name == valores["modoTema"] } ?: ModoTema.SISTEMA,
            altoContraste = valores["altoContraste"] == "true"
        )
    }.getOrDefault(Ajustes())

    fun guardar(ajustes: Ajustes) {
        runCatching {
            SystemFileSystem.sink(fichero).buffered().use {
                it.writeString("modoTema=${ajustes.modoTema.name}\naltoContraste=${ajustes.altoContraste}\n")
            }
        }
    }
}
