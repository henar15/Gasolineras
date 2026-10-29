package com.example.gasolineras.core.theme

import com.example.gasolineras.core.domain.FuelFamily
import com.materialkolor.ktx.toHct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GradientsTest {
    private val modes = listOf(false to false, true to false, false to true, true to true)

    private fun forEveryFamily(check: (dark: Boolean, hc: Boolean, family: FuelFamily, c: FamilyColors) -> Unit) {
        modes.forEach { (dark, hc) ->
            val all = fuelFamilyColorsFor(DEFAULT_HUES, dark, hc)
            FuelFamily.entries.forEach { family -> check(dark, hc, family, all[family]) }
        }
    }

    @Test
    fun `given normal contrast when building the stops then there are two and high contrast keeps one`() =
        forEveryFamily { dark, hc, family, c ->
            val expected = if (hc) 1 else 2
            assertEquals(expected, familyGradientStops(c, hc).size, "$family (oscuro=$dark, alto contraste=$hc)")
        }

    @Test
    fun `given a gradient when reading its stops then both come from the same family hue`() =
        forEveryFamily { dark, hc, family, c ->
            val hues = familyGradientStops(c, hc).map { it.toHct().hue }
            assertTrue(hues.max() - hues.min() <= 8.0, "$family (oscuro=$dark, alto contraste=$hc): $hues")
        }

    @Test
    fun `given a gradient when measuring the figures then they meet contrast on every stop`() =
        forEveryFamily { dark, hc, family, c ->
            val min = if (hc) 7.0 else 4.5
            familyGradientStops(c, hc).forEach { stop ->
                assertTrue(contrast(c.onPanel, stop) >= min, "$family (oscuro=$dark, alto contraste=$hc)")
            }
        }
}
