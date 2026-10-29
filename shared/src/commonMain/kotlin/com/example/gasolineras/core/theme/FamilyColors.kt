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

// A design token like LocalPriceColors: the family colors travel with the theme, not through every parameter list.
@Suppress("CompositionLocalAllowlist")
val LocalFuelFamilyColors = staticCompositionLocalOf<FuelFamilyColors> { error("Sin TemaGasolineras") }

/** Chroma of the chip and of the panel: pastel, the panel a little livelier than the chip. */
private const val CONTAINER_CHROMA = 24.0
private const val PANEL_CHROMA = 36.0

/** The family without a hue of its own borrows the cream and stays quiet. */
private const val OTHER_CHROMA = 8.0

/** HCT tones of a family's colors: chip, panel (top, bottom and figures) and outline. */
private class FamilyTones(
    val container: Double,
    val onContainer: Double,
    val panelStart: Double,
    val panelEnd: Double,
    val onPanel: Double,
    val outline: Double
)

/**
 * Light and dark both paint the panel pastel (as the Mix prototypes do) so the figures keep tone 10; the chip follows
 * the M3 container tones (90/10 in light, 30/90 in dark). High contrast separates the tones further and paints the
 * panel as one solid color (no gradient).
 */
private fun familyTones(dark: Boolean, highContrast: Boolean): FamilyTones = when {
    !dark && !highContrast -> LIGHT_TONES
    dark && !highContrast -> DARK_TONES
    !dark -> LIGHT_HIGH_CONTRAST_TONES
    else -> DARK_HIGH_CONTRAST_TONES
}

private val LIGHT_TONES = FamilyTones(
    container = 90.0, onContainer = 10.0, panelStart = 92.0, panelEnd = 84.0, onPanel = 10.0, outline = 50.0
)
private val DARK_TONES = FamilyTones(
    container = 30.0, onContainer = 90.0, panelStart = 85.0, panelEnd = 76.0, onPanel = 10.0, outline = 60.0
)
private val LIGHT_HIGH_CONTRAST_TONES = FamilyTones(
    container = 90.0, onContainer = 0.0, panelStart = 92.0, panelEnd = 92.0, onPanel = 0.0, outline = 30.0
)
private val DARK_HIGH_CONTRAST_TONES = FamilyTones(
    container = 30.0, onContainer = 100.0, panelStart = 85.0, panelEnd = 85.0, onPanel = 0.0, outline = 80.0
)

/** Colors of a family at [hue] with the tones of [familyTones]; [chroma] is the chip's, the panel is livelier. */
internal fun familyColorsFor(hue: Double, chroma: Double, dark: Boolean, highContrast: Boolean): FamilyColors {
    fun tone(c: Double, t: Double) = Hct.from(hue, c, t).toColor()
    val panelChroma = if (chroma == OTHER_CHROMA) OTHER_CHROMA else PANEL_CHROMA
    val t = familyTones(dark, highContrast)
    return FamilyColors(
        container = tone(chroma, t.container),
        onContainer = tone(chroma, t.onContainer),
        panelStart = tone(panelChroma, t.panelStart),
        panelEnd = tone(panelChroma, t.panelEnd),
        onPanel = tone(chroma, t.onPanel),
        panelOutline = tone(chroma, t.outline)
    )
}

internal fun fuelFamilyColorsFor(hues: ThemeHues, dark: Boolean, highContrast: Boolean): FuelFamilyColors =
    FuelFamilyColors(
        gasoline = familyColorsFor(hues.gasoline, CONTAINER_CHROMA, dark, highContrast),
        diesel = familyColorsFor(hues.diesel, CONTAINER_CHROMA, dark, highContrast),
        gas = familyColorsFor(hues.gas, CONTAINER_CHROMA, dark, highContrast),
        other = familyColorsFor(hues.cream, OTHER_CHROMA, dark, highContrast)
    )
