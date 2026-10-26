package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.SortOrder
import kotlin.test.Test
import kotlin.test.assertEquals

class ShownSortOrderTest {

    @Test
    fun `given no position when choosing the shown order then it is price whatever was chosen`() {
        // GIVEN
        val hasPosition = false

        // WHEN
        val shown = SortOrder.entries.map { shownSortOrder(chosen = it, hasPosition = hasPosition) }

        // THEN
        assertEquals(List(SortOrder.entries.size) { SortOrder.PRICE }, shown)
    }

    @Test
    fun `given a position when choosing the shown order then it is the chosen one`() {
        // GIVEN
        val hasPosition = true

        // WHEN
        val shown = SortOrder.entries.map { shownSortOrder(chosen = it, hasPosition = hasPosition) }

        // THEN
        assertEquals(SortOrder.entries, shown)
    }
}
