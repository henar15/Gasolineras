package com.example.gasolineras.core.settings

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Esquema de mas contraste y superficies opacas en vez de "cristal". */
    val highContrast: Boolean = false
)

/** Pocas claves en un fichero de texto "clave=valor": no compensa una libreria para esto. */
class SettingsRepository(directoryPath: String) {
    private val fileRef = Path(directoryPath, "ajustes.txt")

    fun read(): AppSettings = runCatching {
        if (!SystemFileSystem.exists(fileRef)) return AppSettings()
        val values = SystemFileSystem.source(fileRef).buffered().use { it.readString() }
            .lines()
            .mapNotNull { line -> line.split('=', limit = 2).takeIf { it.size == 2 } }
            .associate { (k, v) -> k.trim() to v.trim() }
        AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == values["modoTema"] } ?: ThemeMode.SYSTEM,
            highContrast = values["altoContraste"] == "true"
        )
    }.getOrDefault(AppSettings())

    fun save(settings: AppSettings) {
        runCatching {
            SystemFileSystem.sink(fileRef).buffered().use {
                it.writeString(
                    listOf(
                        "modoTema=${settings.themeMode.name}",
                        "altoContraste=${settings.highContrast}"
                    ).joinToString(separator = "\n", postfix = "\n")
                )
            }
        }
    }
}
