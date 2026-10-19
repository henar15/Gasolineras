package com.example.gasolineras.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.logo_agla
import com.example.gasolineras.resources.logo_alcampo
import com.example.gasolineras.resources.logo_avia
import com.example.gasolineras.resources.logo_ballenoil
import com.example.gasolineras.resources.logo_cepsa
import com.example.gasolineras.resources.logo_disa
import com.example.gasolineras.resources.logo_eroski
import com.example.gasolineras.resources.logo_galp
import com.example.gasolineras.resources.logo_moeve
import com.example.gasolineras.resources.logo_petronor
import com.example.gasolineras.resources.logo_petroprix
import com.example.gasolineras.resources.logo_plenergy
import com.example.gasolineras.resources.logo_plenoil
import com.example.gasolineras.resources.logo_q8
import com.example.gasolineras.resources.logo_repsol
import com.example.gasolineras.resources.logo_shell
import com.example.gasolineras.resources.logo_tamoil
import org.jetbrains.compose.resources.DrawableResource

/** Un trazo SVG (caja 24×24) con su color de relleno ARGB. */
data class TrazoLogo(val path: String, val color: Long)

/**
 * Identidad visual de una marca para el badge de la tarjeta y el pin del mapa.
 *
 * - [recurso]: logo oficial (símbolo recortado a PNG 144×144 con margen del 8 %) en
 *   composeResources/drawable; [archivo] es su ruta para leer los bytes (pines de Android).
 * - [trazos]: aproximación vectorial propia (caja 24×24), solo para marcas sin logo oficial
 *   descargable. Se pintan en orden; uno posterior puede "recortar" otro con el color del fondo.
 *
 * [fondo] es el color del badge/círculo sobre el que se pinta el logo.
 */
data class IdentidadMarca(
    val marca: String,
    val fondo: Long,
    val trazos: List<TrazoLogo> = emptyList(),
    val recurso: DrawableResource? = null,
    val archivo: String? = null,
)

private const val BLANCO = 0xFFFFFFFF

/** Logo oficial sobre fondo blanco: [nombre] es el sufijo de drawable/logo_<nombre>.png. */
private fun oficial(marca: String, nombre: String, recurso: DrawableResource) =
    IdentidadMarca(marca, BLANCO, recurso = recurso, archivo = "drawable/logo_$nombre.png")

internal val LOGOS: Map<String, IdentidadMarca> = listOf(
    // Logos oficiales (fuentes y licencias en Ajustes > Créditos).
    oficial("REPSOL", "repsol", Res.drawable.logo_repsol),
    oficial("CEPSA", "cepsa", Res.drawable.logo_cepsa),
    oficial("MOEVE", "moeve", Res.drawable.logo_moeve),
    oficial("SHELL", "shell", Res.drawable.logo_shell),
    oficial("GALP", "galp", Res.drawable.logo_galp),
    oficial("PLENOIL", "plenoil", Res.drawable.logo_plenoil),
    oficial("BALLENOIL", "ballenoil", Res.drawable.logo_ballenoil),
    oficial("PETRONOR", "petronor", Res.drawable.logo_petronor),
    oficial("ALCAMPO", "alcampo", Res.drawable.logo_alcampo),
    oficial("PETROPRIX", "petroprix", Res.drawable.logo_petroprix),
    oficial("Q8", "q8", Res.drawable.logo_q8),
    oficial("AVIA", "avia", Res.drawable.logo_avia),
    oficial("DISA", "disa", Res.drawable.logo_disa),
    oficial("EROSKI", "eroski", Res.drawable.logo_eroski),
    oficial("TAMOIL", "tamoil", Res.drawable.logo_tamoil),
    oficial("AGLA", "agla", Res.drawable.logo_agla),
    oficial("PLENERGY", "plenergy", Res.drawable.logo_plenergy),
    // Respaldo: aproximaciones propias (NO son el logo oficial) de las marcas cuya web no ofrece
    // un logo descargable.
    // Flor helios: disco con 8 pétalos, anillo blanco y centro amarillo.
    IdentidadMarca("BP", 0xFF007F00, listOf(
        TrazoLogo(
            "M5.7,12A6.3,6.3 0 1,1 18.3,12A6.3,6.3 0 1,1 5.7,12Z" +
                "M15.8,12A2.5,2.5 0 1,1 20.8,12A2.5,2.5 0 1,1 15.8,12Z" +
                "M13.95,16.45A2.5,2.5 0 1,1 18.95,16.45A2.5,2.5 0 1,1 13.95,16.45Z" +
                "M9.5,18.3A2.5,2.5 0 1,1 14.5,18.3A2.5,2.5 0 1,1 9.5,18.3Z" +
                "M5.05,16.45A2.5,2.5 0 1,1 10.05,16.45A2.5,2.5 0 1,1 5.05,16.45Z" +
                "M3.2,12A2.5,2.5 0 1,1 8.2,12A2.5,2.5 0 1,1 3.2,12Z" +
                "M5.05,7.55A2.5,2.5 0 1,1 10.05,7.55A2.5,2.5 0 1,1 5.05,7.55Z" +
                "M9.5,5.7A2.5,2.5 0 1,1 14.5,5.7A2.5,2.5 0 1,1 9.5,5.7Z" +
                "M13.95,7.55A2.5,2.5 0 1,1 18.95,7.55A2.5,2.5 0 1,1 13.95,7.55Z",
            0xFF99CC00
        ),
        TrazoLogo("M7.2,12A4.8,4.8 0 1,1 16.8,12A4.8,4.8 0 1,1 7.2,12Z", BLANCO),
        TrazoLogo("M8.7,12A3.3,3.3 0 1,1 15.3,12A3.3,3.3 0 1,1 8.7,12Z", 0xFFFFE600),
    )),
    // Escudo rojo con franja amarilla.
    IdentidadMarca("CAMPSA", BLANCO, listOf(
        TrazoLogo("M5,3.5H19V11C19,16 15.5,19 12,20.5C8.5,19 5,16 5,11Z", 0xFFC8102E),
        TrazoLogo("M5,8.2H19V11.2H5Z", 0xFFFFCD00),
    )),
    // Dos puntas de flecha espalda con espalda: roja a la izquierda, azul a la derecha.
    IdentidadMarca("CARREFOUR", BLANCO, listOf(
        TrazoLogo("M10.8,4.5L3.3,12L10.8,19.5L10.8,14.8L8,12L10.8,9.2Z", 0xFFE30613),
        TrazoLogo("M13.2,4.5L20.7,12L13.2,19.5L13.2,14.8L16,12L13.2,9.2Z", 0xFF004E9F),
    )),
    // Gota blanca.
    IdentidadMarca("ESCLATOIL", 0xFF6CB33F, listOf(
        TrazoLogo("M12,3.5L17.03,11.23A6,6 0 1,1 6.97,11.23Z", BLANCO),
    )),
    // Triángulo blanco hacia arriba.
    IdentidadMarca("VALCARCE", 0xFF0069B4, listOf(
        TrazoLogo("M12,4.5L20,18.5L4,18.5Z", BLANCO),
    )),
).associateBy { it.marca }

/** Identidad de una marca ya normalizada con `marcaDe`, o null si no hay logo ni aproximación. */
fun logoDe(marca: String): IdentidadMarca? = LOGOS[marca]

/** La aproximación vectorial como ImageVector de 24×24 (el fondo lo pone el contenedor); null sin trazos. */
fun IdentidadMarca.imageVector(): ImageVector? =
    if (trazos.isEmpty()) null else trazos.fold(
        ImageVector.Builder(
            name = "Logo$marca",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
    ) { builder, trazo ->
        builder.addPath(
            pathData = PathParser().parsePathString(trazo.path).toNodes(),
            fill = SolidColor(Color(trazo.color))
        )
    }.build()
