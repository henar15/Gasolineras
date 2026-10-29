package com.example.gasolineras.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.gasolineras.core.domain.FuelFamily
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.toColor

/**
 * Colors of one fuel family: the chip ([container] and its text), the price panel (a two-stop gradient and the
 * figures on it) and the panel's [panelOutline], which carries the 3:1 against the surface that the pastel panel
 * alone cannot.
 */
@Immutable
data class FamilyColors(
    val container: Color,
    val onContainer: Color,
    val panelStart: Color,
    val panelEnd: Color,
    val onPanel: Color,
    val panelOutline: Color
)

/** The colors of every [FuelFamily]; read one with `colors[family]`. */
@Immutable
data class FuelFamilyColors(
    val gasoline: FamilyColors,
    val diesel: FamilyColors,
    val gas: FamilyColors,
    val other: FamilyColors
) {
    operator fun get(family: FuelFamily): FamilyColors = when (family) {
        FuelFamily.GASOLINE -> gasoline
        FuelFamily.DIESEL -> diesel
        FuelFamily.GAS -> gas
        FuelFamily.OTHER -> other
    }
}

val LocalFuelFamilyColors = staticCompositionLocalOf<FuelFamilyColors> { error("Sin TemaGasolineras") }

/** Chroma of the chip and of the panel: pastel, the panel a little livelier than the chip. */
private const val CONTAINER_CHROMA = 24.0
private const val PANEL_CHROMA = 36.0

/** The family without a hue of its own borrows the cream and stays quiet. */
private const val OTHER_CHROMA = 8.0

/** The figures on the panel are tone 10 (the direction document): near black over a pastel. */
private const val PANEL_TEXT_TONE = 10.0

/**
 * Colors of a family with HCT tones. Light and dark both paint the panel pastel (as the Mix prototypes do) so the
 * figures keep tone 10; the chip follows the M3 container tones (90/10 in light, 30/90 in dark).
 *
 * High contrast separates the tones further and paints the panel as one solid color (no gradient).
 */
internal fun familyColorsFor(hue: Double, chroma: Double, dark: Boolean, highContrast: Boolean): FamilyColors {
    fun tone(c: Double, t: Double) = Hct.from(hue, c, t).toColor()
    val panelChroma = if (chroma == OTHER_CHROMA) OTHER_CHROMA else PANEL_CHROMA
    val container = if (dark) 30.0 else 90.0
    val onContainer = when {
        highContrast -> if (dark) 100.0 else 0.0
        else -> if (dark) 90.0 else 10.0
    }
    val panelStart = if (dark) 85.0 else 92.0
    val panelEnd = when {
        highContrast -> panelStart
        else -> if (dark) 76.0 else 84.0
    }
    val outline = when {
        highContrast -> if (dark) 80.0 else 30.0
        else -> if (dark) 60.0 else 50.0
    }
    return FamilyColors(
        container = tone(chroma, container),
        onContainer = tone(chroma, onContainer),
        panelStart = tone(panelChroma, panelStart),
        panelEnd = tone(panelChroma, panelEnd),
        onPanel = tone(chroma, if (highContrast) 0.0 else PANEL_TEXT_TONE),
        panelOutline = tone(chroma, outline)
    )
}

internal fun fuelFamilyColorsFor(hues: ThemeHues, dark: Boolean, highContrast: Boolean): FuelFamilyColors =
    FuelFamilyColors(
        gasoline = familyColorsFor(hues.gasoline, CONTAINER_CHROMA, dark, highContrast),
        diesel = familyColorsFor(hues.diesel, CONTAINER_CHROMA, dark, highContrast),
        gas = familyColorsFor(hues.gas, CONTAINER_CHROMA, dark, highContrast),
        other = familyColorsFor(hues.cream, OTHER_CHROMA, dark, highContrast)
    )
