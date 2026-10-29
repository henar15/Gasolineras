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
        // Height smaller than peekHeight + topHeight (e.g. landscape or keyboard open)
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
        // The sheet measures (totalHeight - yExpanded): in EXPANDED its top edge sits at yExpanded.
        assertEquals(0, visualOffset(anchorOffset = 150f, yExpanded = 150f))
        assertEquals(350, visualOffset(anchorOffset = 500f, yExpanded = 150f))
        assertEquals(0, visualOffset(anchorOffset = 100f, yExpanded = 150f))
    }

    // R1c: while rotating, a frame can measure a height that is not a number yet or is negative.
    @Test
    fun `given a height that is not a number when computing anchors then every anchor is a finite position`() {
        listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -300f).forEach { height ->
            // WHEN
            val anchors = computeSheetAnchors(height, peekHeight = 120f, topBarHeight = 150f)

            // THEN
            SheetAnchor.entries.forEach { anchor ->
                val y = anchors.positionOf(anchor)
                assertTrue(y.isFinite() && y >= 0f, "$height -> $anchor = $y")
            }
        }
    }

    @Test
    fun `given a peek or top bar that is not a number when computing anchors then they count as zero`() {
        val anchors = computeSheetAnchors(1000f, peekHeight = Float.NaN, topBarHeight = Float.NaN)

        assertEquals(0f, anchors.positionOf(SheetAnchor.EXPANDED))
        assertEquals(500f, anchors.positionOf(SheetAnchor.HALF))
        assertEquals(1000f, anchors.positionOf(SheetAnchor.PEEK))
    }
}
