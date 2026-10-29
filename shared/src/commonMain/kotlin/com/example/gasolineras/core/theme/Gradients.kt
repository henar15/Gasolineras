package com.example.gasolineras.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.example.gasolineras.core.domain.FuelFamily

/**
 * Stops of a family's panel gradient, top to bottom: two tones of the same hue, or a single solid color when
 * [highContrast] asks for it (the fallback also covers any place that cannot paint a gradient).
 */
internal fun familyGradientStops(colors: FamilyColors, highContrast: Boolean): List<Color> =
    if (highContrast) listOf(colors.panelStart) else listOf(colors.panelStart, colors.panelEnd)

/** The panel brush of a [family]: a vertical gradient, or a solid color in high contrast. Never blurred. */
@Composable
fun familyBrush(family: FuelFamily): Brush {
    val colors = LocalFuelFamilyColors.current[family]
    val highContrast = LocalHighContrast.current
    return remember(colors, highContrast) {
        val stops = familyGradientStops(colors, highContrast)
        if (stops.size == 1) SolidColor(stops.first()) else Brush.verticalGradient(stops)
    }
}
