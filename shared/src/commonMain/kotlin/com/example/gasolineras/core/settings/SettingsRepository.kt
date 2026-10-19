package com.example.gasolineras.core.settings

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Higher-contrast scheme and opaque surfaces instead of "glass". */
    val highContrast: Boolean = false
)

/** A few keys in a "key=value" text file: a library is not worth it for this. */
class SettingsRepository(directoryPath: String) {
    private val fileRef = Path(directoryPath, "settings.txt")

    fun read(): AppSettings = runCatching {
        if (!SystemFileSystem.exists(fileRef)) return AppSettings()
        val values = SystemFileSystem.source(fileRef).buffered().use { it.readString() }
            .lines()
            .mapNotNull { line -> line.split('=', limit = 2).takeIf { it.size == 2 } }
            .associate { (k, v) -> k.trim() to v.trim() }
        AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == values["themeMode"] } ?: ThemeMode.SYSTEM,
            highContrast = values["highContrast"] == "true"
        )
    }.getOrDefault(AppSettings())

    fun save(settings: AppSettings) {
        runCatching {
            SystemFileSystem.sink(fileRef).buffered().use {
                it.writeString(
                    listOf(
                        "themeMode=${settings.themeMode.name}",
                        "highContrast=${settings.highContrast}"
                    ).joinToString(separator = "\n", postfix = "\n")
                )
            }
        }
    }
}
