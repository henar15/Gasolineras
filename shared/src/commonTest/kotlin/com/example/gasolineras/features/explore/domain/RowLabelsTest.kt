package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.domain.SortOrder
import kotlin.test.Test
import kotlin.test.assertEquals

/** A row hides a position label only where the order already says it: it is the first row by construction. */
class RowLabelsTest {
    @Test
    fun `given the list by price when labelling a row then the cheapest goes unsaid and the nearest is kept`() {
        assertEquals(RowLabels(cheapest = false, nearest = true), rowLabelsFor(SortOrder.PRICE))
    }

    @Test
    fun `given the list by distance when labelling a row then the nearest goes unsaid and the cheapest is kept`() {
        assertEquals(RowLabels(cheapest = true, nearest = false), rowLabelsFor(SortOrder.DISTANCE))
    }

    @Test
    fun `given the best order when labelling a row then both are kept since neither has to come first`() {
        assertEquals(RowLabels(cheapest = true, nearest = true), rowLabelsFor(SortOrder.BEST))
    }

    @Test
    fun `given the cheapest label hidden when showing a word then only the cheapest one disappears`() {
        val labels = RowLabels(cheapest = false, nearest = true)
        assertEquals(null, labels.shownWord(PriceWord.CHEAPEST))
        assertEquals(PriceWord.CHEAP, labels.shownWord(PriceWord.CHEAP))
        assertEquals(PriceWord.EXPENSIVE, labels.shownWord(PriceWord.EXPENSIVE))
        assertEquals(null, labels.shownWord(null))
    }

    @Test
    fun `given every label shown when showing a word then it is the same word`() {
        PriceWord.entries.forEach { assertEquals(it, RowLabels.ALL.shownWord(it)) }
    }

    @Test
    fun `given tied cheapest stations when cheapest label is shown then only the first keeps the cheapest word`() {
        assertEquals(PriceWord.CHEAPEST, RowLabels.ALL.shownWord(PriceWord.CHEAPEST, isFirstCheapest = true))
        assertEquals(PriceWord.CHEAP, RowLabels.ALL.shownWord(PriceWord.CHEAPEST, isFirstCheapest = false))
        assertEquals(PriceWord.CHEAP, RowLabels.ALL.shownWord(PriceWord.CHEAP, isFirstCheapest = false))
    }
}
