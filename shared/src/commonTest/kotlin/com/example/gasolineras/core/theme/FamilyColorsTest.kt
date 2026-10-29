package com.example.gasolineras.core.theme

import com.example.gasolineras.core.domain.FuelFamily
import com.materialkolor.ktx.toHct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FamilyColorsTest {
    private val modes = listOf(false to false, true to false, false to true, true to true)

    private fun forEveryMode(check: (dark: Boolean, hc: Boolean, family: FuelFamily, c: FamilyColors) -> Unit) {
        modes.forEach { (dark, highContrast) ->
            val colors = fuelFamilyColorsFor(DEFAULT_HUES, dark, highContrast)
            FuelFamily.entries.forEach { family -> check(dark, highContrast, family, colors[family]) }
        }
    }

    @Test
    fun `given each family when measuring its chip then the text meets contrast`() =
        forEveryMode { dark, hc, family, c ->
            val min = if (hc) 7.0 else 4.5
            assertTrue(contrast(c.onContainer, c.container) >= min, "chip $family (oscuro=$dark, alto contraste=$hc)")
        }

    @Test
    fun `given each family when measuring its panel then the figures meet contrast on every stop`() =
        forEveryMode { dark, hc, family, c ->
            val min = if (hc) 7.0 else 4.5
            listOf(c.panelStart, c.panelEnd).forEach { stop ->
                assertTrue(contrast(c.onPanel, stop) >= min, "panel $family (oscuro=$dark, alto contraste=$hc)")
            }
        }

    @Test
    fun `given each family when measuring its outline then it stands out from the surfaces`() =
        forEveryMode { dark, hc, family, c ->
            val surfaces = neutralSurfaces(DEFAULT_HUES.cream, dark)
            listOf("surface", "surfaceContainerLow").forEach { role ->
                assertTrue(
                    contrast(c.panelOutline, surfaces.getValue(role)) >= 3.0,
                    "contorno $family sobre $role (oscuro=$dark, alto contraste=$hc)"
                )
            }
        }

    @Test
    fun `given high contrast when reading the panel then it is a single solid color`() {
        listOf(false, true).forEach { dark ->
            val normal = fuelFamilyColorsFor(DEFAULT_HUES, dark, highContrast = false)
            val high = fuelFamilyColorsFor(DEFAULT_HUES, dark, highContrast = true)
            FuelFamily.entries.forEach { family ->
                assertNotEquals(normal[family].panelStart, normal[family].panelEnd, "$family (oscuro=$dark)")
                assertEquals(high[family].panelStart, high[family].panelEnd, "$family (oscuro=$dark)")
            }
        }
    }

    @Test
    fun `given the three families when reading their hues then each follows its own hue and they differ`() {
        listOf(false, true).forEach { dark ->
            val colors = fuelFamilyColorsFor(DEFAULT_HUES, dark, highContrast = false)
            val expected = mapOf(
                FuelFamily.GASOLINE to DEFAULT_HUES.gasoline,
                FuelFamily.DIESEL to DEFAULT_HUES.diesel,
                FuelFamily.GAS to DEFAULT_HUES.gas
            )
            expected.forEach { (family, hue) ->
                assertEquals(hue, colors[family].container.toHct().hue, 20.0, "$family (oscuro=$dark)")
            }
            assertEquals(3, expected.keys.map { colors[it].container }.toSet().size)
        }
    }
}
