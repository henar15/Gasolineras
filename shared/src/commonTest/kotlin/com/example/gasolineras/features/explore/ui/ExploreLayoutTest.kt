package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.computeSheetAnchors
import kotlin.test.Test
import kotlin.test.assertEquals

class ExploreLayoutTest {

    @Test
    fun `given anchors of a taller window when the window shrinks then the covered height is clamped to zero`() {
        // GIVEN anchors computed for a 2000 px tall window (portrait)
        val anchors = computeSheetAnchors(totalHeight = 2000f, peekHeight = 100f, topBarHeight = 200f)

        // WHEN the layout is already 800 px tall (landscape) but the anchors have not caught up yet
        val covered = coveredHeightPx(totalHeightPx = 800f, anchorPositionPx = anchors.positionOf(SheetAnchor.PEEK))

        // THEN it is 0 instead of the negative value (800 - 1900) that crashes PaddingValues
        assertEquals(0f, covered)
    }

    @Test
    fun `given anchors of the same height when computing the covered height then it is the gap below the anchor`() {
        // GIVEN anchors computed for the current 1000 px tall window
        val anchors = computeSheetAnchors(totalHeight = 1000f, peekHeight = 120f, topBarHeight = 150f)

        // WHEN
        val peek = coveredHeightPx(totalHeightPx = 1000f, anchorPositionPx = anchors.positionOf(SheetAnchor.PEEK))
        val half = coveredHeightPx(totalHeightPx = 1000f, anchorPositionPx = anchors.positionOf(SheetAnchor.HALF))

        // THEN
        assertEquals(120f, peek)
        assertEquals(500f, half)
    }

    @Test
    fun `given a missing anchor when computing the covered height then it counts as zero`() {
        // GIVEN an anchor the sheet does not have (positionOf returns NaN)
        val missing = Float.NaN

        // WHEN
        val covered = coveredHeightPx(totalHeightPx = 1000f, anchorPositionPx = missing)

        // THEN
        assertEquals(0f, covered)
    }
}
