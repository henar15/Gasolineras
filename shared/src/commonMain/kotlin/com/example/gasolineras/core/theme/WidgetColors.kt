package com.example.gasolineras.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.gasolineras.core.domain.FuelFamily

/**
 * The colors of the home screen widget. Glance cannot read MaterialTheme, so they are built here from the same hues
 * and tones as the app's theme: the cream background, its texts and the price panel of every fuel family.
 */
@Immutable
data class WidgetColors(
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val families: FuelFamilyColors,
    val highContrast: Boolean
) {
    /** The gradient of [family]'s price panel, top to bottom; one solid stop with high contrast. */
    fun panelStops(family: FuelFamily): List<Color> = familyGradientStops(families[family], highContrast)
}

fun widgetColors(dark: Boolean, highContrast: Boolean): WidgetColors {
    val hues = DEFAULT_HUES
    val (text, variant) = textOnSurface(hues.cream, dark)
    return WidgetColors(
        surface = neutralSurfaces(hues.cream, dark).getValue("surface"),
        onSurface = text,
        onSurfaceVariant = variant,
        families = fuelFamilyColorsFor(hues, dark, highContrast),
        highContrast = highContrast
    )
}
