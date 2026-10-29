package com.example.gasolineras.core.theme

import com.example.gasolineras.core.domain.FuelFamily
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The home screen widget cannot read MaterialTheme: its colors must keep the same contrasts by themselves. */
class WidgetColorsTest {
    private val modes = listOf(false, true).flatMap { dark -> listOf(false, true).map { dark to it } }

    @Test
    fun `given every mode and family when painting the price panel then the figures read on every stop`() {
        modes.forEach { (dark, highContrast) ->
            val colors = widgetColors(dark, highContrast)
            FuelFamily.entries.forEach { family ->
                colors.panelStops(family).forEach { stop ->
                    val ratio = contrast(colors.families[family].onPanel, stop)
                    assertTrue(ratio >= 4.5, "dark=$dark hc=$highContrast $family: $ratio")
                }
            }
        }
    }

    @Test
    fun `given every mode when writing on the widget background then both text colors read`() {
        modes.forEach { (dark, highContrast) ->
            val colors = widgetColors(dark, highContrast)
            assertTrue(contrast(colors.onSurface, colors.surface) >= 4.5, "dark=$dark hc=$highContrast onSurface")
            assertTrue(contrast(colors.onSurfaceVariant, colors.surface) >= 4.5, "dark=$dark hc=$highContrast variant")
        }
    }

    @Test
    fun `given every mode and family when outlining the panel then the outline stands out of the background`() {
        modes.forEach { (dark, highContrast) ->
            val colors = widgetColors(dark, highContrast)
            FuelFamily.entries.forEach { family ->
                val ratio = contrast(colors.families[family].panelOutline, colors.surface)
                assertTrue(ratio >= 3.0, "dark=$dark hc=$highContrast $family: $ratio")
            }
        }
    }

    @Test
    fun `given high contrast when painting the price panel then it is one solid color`() {
        listOf(false, true).forEach { dark ->
            assertEquals(1, widgetColors(dark, highContrast = true).panelStops(FuelFamily.GASOLINE).size)
        }
    }
}
