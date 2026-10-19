package com.example.gasolineras.core.theme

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
data class LogoStroke(val path: String, val color: Long)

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
data class BrandIdentity(
    val brand: String,
    val background: Long,
    val strokes: List<LogoStroke> = emptyList(),
    val resource: DrawableResource? = null,
    val file: String? = null,
)

private const val WHITE = 0xFFFFFFFF

/** Logo oficial sobre fondo blanco: [nombre] es el sufijo de drawable/logo_<nombre>.png. */
private fun official(brand: String, name: String, resource: DrawableResource) =
    BrandIdentity(brand, WHITE, resource = resource, file = "drawable/logo_$name.png")

internal val LOGOS: Map<String, BrandIdentity> = listOf(
    // Logos oficiales (fuentes y licencias en Ajustes > Créditos).
    official("REPSOL", "repsol", Res.drawable.logo_repsol),
    official("CEPSA", "cepsa", Res.drawable.logo_cepsa),
    official("MOEVE", "moeve", Res.drawable.logo_moeve),
    official("SHELL", "shell", Res.drawable.logo_shell),
    official("GALP", "galp", Res.drawable.logo_galp),
    official("PLENOIL", "plenoil", Res.drawable.logo_plenoil),
    official("BALLENOIL", "ballenoil", Res.drawable.logo_ballenoil),
    official("PETRONOR", "petronor", Res.drawable.logo_petronor),
    official("ALCAMPO", "alcampo", Res.drawable.logo_alcampo),
    official("PETROPRIX", "petroprix", Res.drawable.logo_petroprix),
    official("Q8", "q8", Res.drawable.logo_q8),
    official("AVIA", "avia", Res.drawable.logo_avia),
    official("DISA", "disa", Res.drawable.logo_disa),
    official("EROSKI", "eroski", Res.drawable.logo_eroski),
    official("TAMOIL", "tamoil", Res.drawable.logo_tamoil),
    official("AGLA", "agla", Res.drawable.logo_agla),
    official("PLENERGY", "plenergy", Res.drawable.logo_plenergy),
    // Respaldo: aproximaciones propias (NO son el logo oficial) de las marcas cuya web no ofrece
    // un logo descargable.
    // Flor helios: disco con 8 pétalos, anillo blanco y centro amarillo.
    BrandIdentity("BP", 0xFF007F00, listOf(
        LogoStroke(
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
        LogoStroke("M7.2,12A4.8,4.8 0 1,1 16.8,12A4.8,4.8 0 1,1 7.2,12Z", WHITE),
        LogoStroke("M8.7,12A3.3,3.3 0 1,1 15.3,12A3.3,3.3 0 1,1 8.7,12Z", 0xFFFFE600),
    )),
    // Escudo rojo con franja amarilla.
    BrandIdentity("CAMPSA", WHITE, listOf(
        LogoStroke("M5,3.5H19V11C19,16 15.5,19 12,20.5C8.5,19 5,16 5,11Z", 0xFFC8102E),
        LogoStroke("M5,8.2H19V11.2H5Z", 0xFFFFCD00),
    )),
    // Dos puntas de flecha espalda con espalda: roja a la izquierda, azul a la derecha.
    BrandIdentity("CARREFOUR", WHITE, listOf(
        LogoStroke("M10.8,4.5L3.3,12L10.8,19.5L10.8,14.8L8,12L10.8,9.2Z", 0xFFE30613),
        LogoStroke("M13.2,4.5L20.7,12L13.2,19.5L13.2,14.8L16,12L13.2,9.2Z", 0xFF004E9F),
    )),
    // Gota blanca.
    BrandIdentity("ESCLATOIL", 0xFF6CB33F, listOf(
        LogoStroke("M12,3.5L17.03,11.23A6,6 0 1,1 6.97,11.23Z", WHITE),
    )),
    // Triángulo blanco hacia arriba.
    BrandIdentity("VALCARCE", 0xFF0069B4, listOf(
        LogoStroke("M12,4.5L20,18.5L4,18.5Z", WHITE),
    )),
).associateBy { it.brand }

/** Identidad de una marca ya normalizada con `marcaDe`, o null si no hay logo ni aproximación. */
fun logoOf(brand: String): BrandIdentity? = LOGOS[brand]

/** La aproximación vectorial como ImageVector de 24×24 (el fondo lo pone el contenedor); null sin trazos. */
fun BrandIdentity.imageVector(): ImageVector? =
    if (strokes.isEmpty()) null else strokes.fold(
        ImageVector.Builder(
            name = "Logo$brand",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
    ) { builder, strokeData ->
        builder.addPath(
            pathData = PathParser().parsePathString(strokeData.path).toNodes(),
            fill = SolidColor(Color(strokeData.color))
        )
    }.build()
