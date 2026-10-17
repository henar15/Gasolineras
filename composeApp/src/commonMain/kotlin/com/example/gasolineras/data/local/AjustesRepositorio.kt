package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Vehiculo
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

enum class ModoTema { SISTEMA, CLARO, OSCURO }

data class Ajustes(
    val modoTema: ModoTema = ModoTema.SISTEMA,
    /** Esquema de mas contraste y superficies opacas en vez de "cristal". */
    val altoContraste: Boolean = false,
    /**
     * Legado: el coche vive ahora en los perfiles y nadie lo modifica aqui. Se lee para migrarlo a perfiles.json
     * y se reescribe tal cual al guardar, para no perderlo si esa migracion no llego a escribirse.
     */
    val vehiculo: Vehiculo = Vehiculo()
)

/** Pocas claves en un fichero de texto "clave=valor": no compensa una libreria para esto. */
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
            altoContraste = valores["altoContraste"] == "true",
            vehiculo = Vehiculo(
                litrosDeposito = valores["litrosDeposito"]?.toIntOrNull()
                    ?.coerceIn(Vehiculo.RANGO_DEPOSITO) ?: Vehiculo().litrosDeposito,
                consumoL100 = valores["consumoL100"]?.toDoubleOrNull()
                    ?.coerceIn(Vehiculo.RANGO_CONSUMO) ?: Vehiculo().consumoL100,
                bifuelGlp = valores["bifuelGlp"] == "true",
                // "gasolinaBifuel" es la clave antigua (antes de admitir diesel).
                combustibleBase = Vehiculo.COMBUSTIBLES_BASE_GLP.firstOrNull {
                    it.name == (valores["combustibleBase"] ?: valores["gasolinaBifuel"])
                } ?: Combustible.GASOLINA_95_E5,
                litrosDepositoGlp = valores["litrosDepositoGlp"]?.toIntOrNull()
                    ?.coerceIn(Vehiculo.RANGO_DEPOSITO_GLP) ?: Vehiculo().litrosDepositoGlp,
                consumoGlpL100 = valores["consumoGlpL100"]?.toDoubleOrNull()
                    ?.coerceIn(Vehiculo.RANGO_CONSUMO_GLP) ?: Vehiculo().consumoGlpL100,
                sustitucionDiesel = valores["sustitucionDiesel"]?.toDoubleOrNull()
                    ?.coerceIn(Vehiculo.RANGO_SUSTITUCION) ?: Vehiculo.SUSTITUCION_POR_DEFECTO
            )
        )
    }.getOrDefault(Ajustes())

    fun guardar(ajustes: Ajustes) {
        runCatching {
            SystemFileSystem.sink(fichero).buffered().use {
                it.writeString(
                    listOf(
                        "modoTema=${ajustes.modoTema.name}",
                        "altoContraste=${ajustes.altoContraste}",
                        // Coche heredado (legado), sin cambios: respaldo de la migracion a perfiles.json.
                        "litrosDeposito=${ajustes.vehiculo.litrosDeposito}",
                        "consumoL100=${ajustes.vehiculo.consumoL100}",
                        "bifuelGlp=${ajustes.vehiculo.bifuelGlp}",
                        "combustibleBase=${ajustes.vehiculo.combustibleBase.name}",
                        "sustitucionDiesel=${ajustes.vehiculo.sustitucionDiesel}",
                        "litrosDepositoGlp=${ajustes.vehiculo.litrosDepositoGlp}",
                        "consumoGlpL100=${ajustes.vehiculo.consumoGlpL100}"
                    ).joinToString(separator = "\n", postfix = "\n")
                )
            }
        }
    }
}
