package com.example.gasolineras.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.materialkolor.ktx.toHct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeTest {
    @Test
    fun `given the neutral surfaces when checking then they have no tint`() {
        listOf(false, true).forEach { dark ->
            neutralSurfaces(SEED_HUE, dark).values.forEach { c ->
                assertTrue(c.toHct().chroma <= 6.0, "superficie con tinte (oscuro=$dark): ${c.toHct().chroma}")
            }
        }
    }

    @Test
    fun `given light and dark themes when measuring then contrast meets WCAG`() {
        listOf(false, true).forEach { dark ->
            val upper = neutralSurfaces(SEED_HUE, dark)
            val text = textOnSurface(SEED_HUE, dark) // onSurface / onSurfaceVariant
            upper.forEach { (role, background) ->
                assertTrue(contrast(text.first, background) >= 4.5, "onSurface sobre $role (oscuro=$dark)")
                assertTrue(contrast(text.second, background) >= 4.5, "onSurfaceVariant sobre $role (oscuro=$dark)")
            }
            val p = priceColorsFor(SEED_HUE, dark)
            assertTrue(contrast(p.onCheapContainer, p.cheapContainer) >= 4.5)
            assertTrue(contrast(p.onExpensiveContainer, p.expensiveContainer) >= 4.5)
            assertTrue(contrast(p.cheap, upper.getValue("surfaceContainerLow")) >= 4.5, "ahorro en verde sobre la tarjeta")
        }
    }

    @Test
    fun `given the surfaces when checking then light is near white and dark is graphite`() {
        assertEquals(98.0, neutralSurfaces(SEED_HUE, false).getValue("surface").toHct().tone, 1.0)
        assertEquals(6.0, neutralSurfaces(SEED_HUE, true).getValue("surface").toHct().tone, 1.0)
    }

    @Test
    fun `given the price colors when checking then chroma stays sober`() {
        listOf(false, true).forEach { dark ->
            val p = priceColorsFor(SEED_HUE, dark)
            listOf(p.cheap, p.expensive, p.notice).forEach { c ->
                assertTrue(c.toHct().chroma <= 37.0, "precio demasiado saturado (oscuro=$dark): ${c.toHct().chroma}")
            }
        }
    }

    @Test
    fun `given glass over the worst map background when checking then text stays legible`() {
        // Peor caso de mapa: claro = negro y blanco; oscuro = #202020 y blanco.
        listOf(false, true).forEach { dark ->
            val glass = neutralSurfaces(SEED_HUE, dark).getValue("surfaceContainerLowest")
            val (onSurface, onSurfaceVariant) = textOnSurface(SEED_HUE, dark)
            val backgrounds = if (dark) listOf(Color(0xFF202020), Color.White) else listOf(Color.Black, Color.White)
            backgrounds.forEach { mapInstance ->
                val mix = glass.copy(alpha = glassAlpha(dark, false)).compositeOver(mapInstance)
                assertTrue(contrast(onSurface, mix) >= 4.5, "onSurface sobre vidrio (oscuro=$dark, mapa=$mapInstance)")
                assertTrue(contrast(onSurfaceVariant, mix) >= 4.5, "onSurfaceVariant sobre vidrio (oscuro=$dark, mapa=$mapInstance)")
            }
        }
    }
}
