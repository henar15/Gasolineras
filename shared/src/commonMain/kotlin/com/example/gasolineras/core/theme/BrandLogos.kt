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

/** An SVG stroke (24×24 box) with its ARGB fill color. */
data class LogoStroke(val path: String, val color: Long)

/**
 * Visual identity of a brand for the card badge and the map pin.
 *
 * - [resource]: official logo (symbol cropped to a 144×144 PNG with an 8 % margin) in composeResources/drawable;
 *   [file] is its path to read the bytes (Android pins).
 * - [strokes]: own vector approximation (24×24 box), only for brands without a downloadable official logo. They are
 *   painted in order; a later one can "cut out" another with the background color.
 *
 * [background] is the color of the badge/circle on which the logo is painted.
 */
data class BrandIdentity(
    val brand: String,
    val background: Long,
    val strokes: List<LogoStroke> = emptyList(),
    val resource: DrawableResource? = null,
    val file: String? = null,
)

private const val WHITE = 0xFFFFFFFF

/** Official logo on a white background: [name] is the suffix of drawable/logo_<name>.png. */
private fun official(brand: String, name: String, resource: DrawableResource) =
    BrandIdentity(brand, WHITE, resource = resource, file = "drawable/logo_$name.png")

internal val LOGOS: Map<String, BrandIdentity> = listOf(
    // Official logos (sources and licenses in Settings > Credits).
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
    // Fallback: own approximations (NOT the official logo) of the brands whose website offers no downloadable logo.
    // Helios flower: disc with 8 petals, white ring and yellow center.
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
    // Red shield with a yellow stripe.
    BrandIdentity("CAMPSA", WHITE, listOf(
        LogoStroke("M5,3.5H19V11C19,16 15.5,19 12,20.5C8.5,19 5,16 5,11Z", 0xFFC8102E),
        LogoStroke("M5,8.2H19V11.2H5Z", 0xFFFFCD00),
    )),
    // Two arrowheads back to back: red on the left, blue on the right.
    BrandIdentity("CARREFOUR", WHITE, listOf(
        LogoStroke("M10.8,4.5L3.3,12L10.8,19.5L10.8,14.8L8,12L10.8,9.2Z", 0xFFE30613),
        LogoStroke("M13.2,4.5L20.7,12L13.2,19.5L13.2,14.8L16,12L13.2,9.2Z", 0xFF004E9F),
    )),
    // White drop.
    BrandIdentity("ESCLATOIL", 0xFF6CB33F, listOf(
        LogoStroke("M12,3.5L17.03,11.23A6,6 0 1,1 6.97,11.23Z", WHITE),
    )),
    // White triangle pointing up.
    BrandIdentity("VALCARCE", 0xFF0069B4, listOf(
        LogoStroke("M12,4.5L20,18.5L4,18.5Z", WHITE),
    )),
).associateBy { it.brand }

/** Identity of a brand already normalized with `brandOf`, or null if there is no logo or approximation. */
fun logoOf(brand: String): BrandIdentity? = LOGOS[brand]

/** The vector approximation as a 24×24 ImageVector (the container supplies the background); null without strokes. */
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
