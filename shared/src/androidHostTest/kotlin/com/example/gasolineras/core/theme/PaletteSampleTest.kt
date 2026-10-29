package com.example.gasolineras.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.toArgb
import com.example.gasolineras.core.domain.FuelFamily
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.toColor
import java.io.File
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Temporary (P2 of R8): checks the contrast pairs of three candidate palettes and writes
 * `build/reports/r8-paleta.html` so the user can compare them in light, dark and high contrast. Deleted when P2 is
 * answered.
 */
class PaletteSampleTest {
    private class Candidate(val name: String, val hues: ThemeHues)

    private val candidates = listOf(
        Candidate("A · lila más azul", DEFAULT_HUES.copy(action = DEFAULT_HUES.action - 15.0)),
        Candidate("B · lila centrado", DEFAULT_HUES),
        Candidate("C · lila más rosa", DEFAULT_HUES.copy(action = DEFAULT_HUES.action + 15.0))
    )
    private val modes = listOf(
        Mode("Claro", dark = false, highContrast = false), Mode("Oscuro", dark = true, highContrast = false),
        Mode("Claro, alto contraste", dark = false, highContrast = true),
        Mode("Oscuro, alto contraste", dark = true, highContrast = true)
    )

    private class Mode(val name: String, val dark: Boolean, val highContrast: Boolean)

    @Test
    fun `given the three candidate palettes when measuring then every pair meets contrast`() {
        candidates.forEach { candidate ->
            modes.forEach { mode ->
                val where = "${candidate.name} / ${mode.name}"
                val surfaces = neutralSurfaces(candidate.hues.cream, mode.dark)
                val text = textOnSurface(candidate.hues.cream, mode.dark)
                assertTrue(contrast(text.first, surfaces.getValue("surfaceContainerLow")) >= 4.5, "texto $where")
                val min = if (mode.highContrast) 7.0 else 4.5
                val families = fuelFamilyColorsFor(candidate.hues, mode.dark, mode.highContrast)
                FuelFamily.entries.forEach { family ->
                    val c = families[family]
                    assertTrue(contrast(c.onContainer, c.container) >= min, "chip $family $where")
                    assertTrue(contrast(c.onPanel, c.panelStart) >= min, "panel $family $where")
                    assertTrue(contrast(c.onPanel, c.panelEnd) >= min, "panel final $family $where")
                    assertTrue(contrast(c.panelOutline, surfaces.getValue("surface")) >= 3.0, "contorno $family $where")
                }
            }
        }
    }

    @Test
    fun `given the three candidate palettes when writing the sample then the report exists`() {
        val html = buildString {
            append("<!doctype html><meta charset=utf-8><title>R8 · paletas</title><style>")
            append("body{font-family:system-ui,sans-serif;margin:16px}h1{font-size:20px}")
            append("h2{font-size:16px;margin:20px 0 6px}")
            append(".row{display:flex;gap:12px;flex-wrap:wrap}.cell{flex:1 1 300px;border-radius:16px;padding:12px}")
            append(".cell h3{font-size:12px;margin:0 0 8px;font-weight:600}.chips{display:flex;gap:6px;margin:6px 0}")
            append(".chip{border-radius:999px;padding:4px 10px;font-size:12px}")
            append(".btn{display:inline-block;padding:8px 16px;")
            append("border-radius:999px;font-size:13px}.panel{border-radius:16px;padding:10px 14px;margin:6px 0;")
            append("font-variant-numeric:tabular-nums;font-weight:900;font-size:22px;")
            append("display:inline-block;margin-right:8px}")
            append("</style><h1>R8 · tres juegos de paleta</h1>")
            candidates.forEach { candidate ->
                append("<h2>${candidate.name} · ΔE mínima entre los contenedores de familia (oscuro): ")
                append("${"%.1f".format(minFamilyDistance(candidate.hues))}</h2><div class=row>")
                modes.forEach { mode -> append(cell(candidate, mode)) }
                append("</div>")
            }
        }
        val file = File("build/reports/r8-paleta.html")
        file.parentFile?.mkdirs()
        file.writeText(html)
        assertTrue(file.length() > 1000)
    }

    private fun cell(candidate: Candidate, mode: Mode): String {
        val hues = candidate.hues
        val surfaces = neutralSurfaces(hues.cream, mode.dark)
        val (onSurface, _) = textOnSurface(hues.cream, mode.dark)
        val primary = Hct.from(hues.action, 48.0, if (mode.dark) 80.0 else 40.0).toColor()
        val onPrimary = Hct.from(hues.action, 48.0, if (mode.dark) 20.0 else 100.0).toColor()
        val families = fuelFamilyColorsFor(hues, mode.dark, mode.highContrast)
        return buildString {
            val surface = surfaces.getValue("surface").css()
            append("<div class=cell style=\"background:$surface;color:${onSurface.css()}\">")
            append("<h3>${mode.name}</h3>")
            append("<span class=btn style=\"background:${primary.css()};color:${onPrimary.css()}\">")
            append("Cómo llegar</span><div class=chips>")
            FuelFamily.entries.forEach { family ->
                val c = families[family]
                append("<span class=chip style=\"background:${c.container.css()};")
                append("color:${c.onContainer.css()}\">$family</span>")
            }
            append("</div>")
            FuelFamily.entries.forEach { family ->
                val c = families[family]
                val background = if (mode.highContrast) c.panelStart.css() else {
                    "linear-gradient(${c.panelStart.css()},${c.panelEnd.css()})"
                }
                append("<span class=panel style=\"background:$background;color:${c.onPanel.css()};")
                append("border:2px solid ${c.panelOutline.css()}\">1,599</span>")
            }
            append("</div>")
        }
    }

    /** Smallest CIELAB distance (dE76) between the dark chips of the three families: how well they tell apart. */
    private fun minFamilyDistance(hues: ThemeHues): Double {
        val c = fuelFamilyColorsFor(hues, dark = true, highContrast = false)
        val chips = listOf(c.gasoline.container, c.diesel.container, c.gas.container)
        return chips.indices.flatMap { i -> (i + 1 until chips.size).map { j -> distance(chips[i], chips[j]) } }.min()
    }

    private fun distance(a: Color, b: Color): Double {
        val x = a.convert(ColorSpaces.CieLab)
        val y = b.convert(ColorSpaces.CieLab)
        val dl = (x.red - y.red).toDouble()
        val da = (x.green - y.green).toDouble()
        val db = (x.blue - y.blue).toDouble()
        return sqrt(dl * dl + da * da + db * db)
    }

    private fun Color.css(): String = "#%06x".format(toArgb() and 0xFFFFFF)
}
