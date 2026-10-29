package com.example.gasolineras.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.materialkolor.ktx.toHct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeTest {
    private val cream = DEFAULT_HUES.cream

    @Test
    fun `given the seed when reading its hue then it comes from the action hue`() {
        assertEquals(DEFAULT_HUES.action, seedColor(DEFAULT_HUES).toHct().hue, 2.0)
    }

    @Test
    fun `given the surfaces when checking then they carry a faint cream tint`() {
        listOf(false, true).forEach { dark ->
            neutralSurfaces(cream, dark).forEach { (role, c) ->
                val hct = c.toHct()
                assertTrue(hct.chroma <= 8.0, "$role demasiado teñida (oscuro=$dark): ${hct.chroma}")
                // Pure white (tone 100) has no hue; every other surface must lean towards the cream.
                if (hct.tone < 99.0) assertEquals(cream, hct.hue, 20.0, "matiz de $role (oscuro=$dark)")
            }
        }
        assertTrue(neutralSurfaces(cream, false).getValue("surfaceContainerLow").toHct().chroma >= 2.0, "sin crema")
    }

    @Test
    fun `given light and dark themes when measuring then contrast meets WCAG`() {
        listOf(false, true).forEach { dark ->
            val upper = neutralSurfaces(cream, dark)
            val text = textOnSurface(cream, dark) // onSurface / onSurfaceVariant
            upper.forEach { (role, background) ->
                assertTrue(contrast(text.first, background) >= 4.5, "onSurface sobre $role (oscuro=$dark)")
                assertTrue(contrast(text.second, background) >= 4.5, "onSurfaceVariant sobre $role (oscuro=$dark)")
            }
            val p = priceColorsFor(DEFAULT_HUES.action, dark)
            assertTrue(contrast(p.onCheapContainer, p.cheapContainer) >= 4.5)
            assertTrue(contrast(p.onExpensiveContainer, p.expensiveContainer) >= 4.5)
            assertTrue(contrast(p.cheap, upper.getValue("surfaceContainerLow")) >= 4.5, "ahorro en verde sobre la tarjeta")
        }
    }

    @Test
    fun `given the surfaces when checking then light is near white and dark is graphite`() {
        assertEquals(98.0, neutralSurfaces(cream, false).getValue("surface").toHct().tone, 1.0)
        assertEquals(6.0, neutralSurfaces(cream, true).getValue("surface").toHct().tone, 1.0)
    }

    @Test
    fun `given the price colors when checking then chroma stays sober`() {
        listOf(false, true).forEach { dark ->
            val p = priceColorsFor(DEFAULT_HUES.action, dark)
            listOf(p.cheap, p.expensive, p.notice).forEach { c ->
                assertTrue(c.toHct().chroma <= 37.0, "precio demasiado saturado (oscuro=$dark): ${c.toHct().chroma}")
            }
        }
    }

    @Test
    fun `given glass over the worst map background when checking then text stays legible`() {
        // Worst map case: light = black and white; dark = #202020 and white.
        listOf(false, true).forEach { dark ->
            val glass = neutralSurfaces(cream, dark).getValue("surfaceContainerLowest")
            val (onSurface, onSurfaceVariant) = textOnSurface(cream, dark)
            val backgrounds = if (dark) listOf(Color(0xFF202020), Color.White) else listOf(Color.Black, Color.White)
            backgrounds.forEach { mapInstance ->
                val mix = glass.copy(alpha = glassAlpha(dark, false)).compositeOver(mapInstance)
                assertTrue(contrast(onSurface, mix) >= 4.5, "onSurface sobre vidrio (oscuro=$dark, mapa=$mapInstance)")
                assertTrue(contrast(onSurfaceVariant, mix) >= 4.5, "onSurfaceVariant sobre vidrio (oscuro=$dark, mapa=$mapInstance)")
            }
        }
    }
}
