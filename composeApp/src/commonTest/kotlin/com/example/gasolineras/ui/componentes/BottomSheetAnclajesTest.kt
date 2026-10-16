package com.example.gasolineras.ui.componentes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BottomSheetAnclajesTest {

    @Test
    fun calculoDeOffsetsRespetaLimites() {
        val alturaTotal = 1000f
        val altoPeek = 120f
        val altoTop = 150f
        val anchors = calcularAnclajesSheet(alturaTotal, altoPeek, altoTop)

        val yExpanded = anchors.positionOf(AnclajeSheet.EXPANDED)
        val yHalf = anchors.positionOf(AnclajeSheet.HALF)
        val yPeek = anchors.positionOf(AnclajeSheet.PEEK)

        assertEquals(150f, yExpanded)
        assertEquals(500f, yHalf)
        assertEquals(880f, yPeek)

        assertTrue(yExpanded < yHalf, "Expanded debe quedar más arriba que Half (menor Y)")
        assertTrue(yHalf < yPeek, "Half debe quedar más arriba que Peek (menor Y)")
    }

    @Test
    fun pantallaPequenaNoLanzaExcepcion() {
        // Altura menor que altoPeek + altoTop (e.g. horizontal o teclado abierto)
        val anchors = calcularAnclajesSheet(altoTotal = 200f, altoPeek = 120f, altoTopBar = 150f)
        val yExpanded = anchors.positionOf(AnclajeSheet.EXPANDED)
        val yHalf = anchors.positionOf(AnclajeSheet.HALF)
        val yPeek = anchors.positionOf(AnclajeSheet.PEEK)

        assertEquals(80f, yPeek)
        assertEquals(80f, yExpanded)
        assertEquals(80f, yHalf)
    }
}
