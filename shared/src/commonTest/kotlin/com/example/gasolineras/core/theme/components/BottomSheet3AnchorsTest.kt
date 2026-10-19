package com.example.gasolineras.core.theme.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BottomSheetAnclajesTest {

    @Test
    fun `given anchors when computing offsets then they respect the limits`() {
        val fullHeight = 1000f
        val peekHeight = 120f
        val topHeight = 150f
        val anchors = computeSheetAnchors(fullHeight, peekHeight, topHeight)

        val yExpanded = anchors.positionOf(SheetAnchor.EXPANDED)
        val yHalf = anchors.positionOf(SheetAnchor.HALF)
        val yPeek = anchors.positionOf(SheetAnchor.PEEK)

        assertEquals(150f, yExpanded)
        assertEquals(500f, yHalf)
        assertEquals(880f, yPeek)

        assertTrue(yExpanded < yHalf, "Expanded debe quedar más arriba que Half (menor Y)")
        assertTrue(yHalf < yPeek, "Half debe quedar más arriba que Peek (menor Y)")
    }

    @Test
    fun `given a small screen when computing anchors then it does not throw`() {
        // Altura menor que altoPeek + altoTop (e.g. horizontal o teclado abierto)
        val anchors = computeSheetAnchors(totalHeight = 200f, peekHeight = 120f, topBarHeight = 150f)
        val yExpanded = anchors.positionOf(SheetAnchor.EXPANDED)
        val yHalf = anchors.positionOf(SheetAnchor.HALF)
        val yPeek = anchors.positionOf(SheetAnchor.PEEK)

        assertEquals(80f, yPeek)
        assertEquals(80f, yExpanded)
        assertEquals(80f, yHalf)
    }

    @Test
    fun `given a header area when computing the visual offset then it is subtracted`() {
        // El sheet mide (altoTotal - yExpanded): en EXPANDED su borde superior queda en yExpanded.
        assertEquals(0, visualOffset(anchorOffset = 150f, yExpanded = 150f))
        assertEquals(350, visualOffset(anchorOffset = 500f, yExpanded = 150f))
        assertEquals(0, visualOffset(anchorOffset = 100f, yExpanded = 150f))
    }
}
