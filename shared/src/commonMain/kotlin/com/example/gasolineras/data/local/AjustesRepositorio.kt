package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.Vehicle
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Esquema de mas contraste y superficies opacas en vez de "cristal". */
    val highContrast: Boolean = false,
    /**
     * Legado: el coche vive ahora en los perfiles y nadie lo modifica aqui. Se lee para migrarlo a perfiles.json
     * y se reescribe tal cual al guardar, para no perderlo si esa migracion no llego a escribirse.
     */
    val vehicle: Vehicle = Vehicle()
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
            highContrast = values["altoContraste"] == "true",
            vehicle = Vehicle(
                tankLiters = values["litrosDeposito"]?.toIntOrNull()
                    ?.coerceIn(Vehicle.TANK_RANGE) ?: Vehicle().tankLiters,
                consumptionL100 = values["consumoL100"]?.toDoubleOrNull()
                    ?.coerceIn(Vehicle.CONSUMPTION_RANGE) ?: Vehicle().consumptionL100,
                bifuelLpg = values["bifuelGlp"] == "true",
                // "gasolinaBifuel" es la clave antigua (antes de admitir diesel).
                baseFuel = Vehicle.BASE_LPG_FUELS.firstOrNull {
                    it.name == (values["combustibleBase"] ?: values["gasolinaBifuel"])
                } ?: FuelType.GASOLINE_95_E5,
                lpgTankLiters = values["litrosDepositoGlp"]?.toIntOrNull()
                    ?.coerceIn(Vehicle.LPG_TANK_RANGE) ?: Vehicle().lpgTankLiters,
                lpgConsumptionL100 = values["consumoGlpL100"]?.toDoubleOrNull()
                    ?.coerceIn(Vehicle.LPG_CONSUMPTION_RANGE) ?: Vehicle().lpgConsumptionL100,
                dieselSubstitution = values["sustitucionDiesel"]?.toDoubleOrNull()
                    ?.coerceIn(Vehicle.SUBSTITUTION_RANGE) ?: Vehicle.DEFAULT_SUBSTITUTION
            )
        )
    }.getOrDefault(AppSettings())

    fun save(settings: AppSettings) {
        runCatching {
            SystemFileSystem.sink(fileRef).buffered().use {
                it.writeString(
                    listOf(
                        "modoTema=${settings.themeMode.name}",
                        "altoContraste=${settings.highContrast}",
                        // Coche heredado (legado), sin cambios: respaldo de la migracion a perfiles.json.
                        "litrosDeposito=${settings.vehicle.tankLiters}",
                        "consumoL100=${settings.vehicle.consumptionL100}",
                        "bifuelGlp=${settings.vehicle.bifuelLpg}",
                        "combustibleBase=${settings.vehicle.baseFuel.name}",
                        "sustitucionDiesel=${settings.vehicle.dieselSubstitution}",
                        "litrosDepositoGlp=${settings.vehicle.lpgTankLiters}",
                        "consumoGlpL100=${settings.vehicle.lpgConsumptionL100}"
                    ).joinToString(separator = "\n", postfix = "\n")
                )
            }
        }
    }
}
