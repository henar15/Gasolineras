package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.domain.ZonePosition
import kotlin.test.Test
import kotlin.test.assertEquals

/** The detail writes each scope as one sentence: the cheapest, the cheapest tied with others, or a position. */
class ScopeLineTest {
    @Test
    fun `given the only cheapest station when writing its scope then it is the cheapest of all`() {
        val position = ZonePosition(rank = 1, total = 208, tiedWith = 0, word = PriceWord.CHEAPEST)
        assertEquals(ScopeLine.Cheapest(total = 208), scopeLine(position))
    }

    @Test
    fun `given a station tied at the lowest price when writing its scope then it says how many share it`() {
        val position = ZonePosition(rank = 1, total = 208, tiedWith = 8, word = PriceWord.CHEAPEST)
        assertEquals(ScopeLine.TiedCheapest(others = 8, total = 208), scopeLine(position))
    }

    @Test
    fun `given a station further down when writing its scope then it is its position`() {
        val position = ZonePosition(rank = 66, total = 856, tiedWith = 2, word = PriceWord.AVERAGE)
        assertEquals(ScopeLine.Ranked(rank = 66, total = 856), scopeLine(position))
    }

    @Test
    fun `given the province rank when writing its scope then the same rules apply`() {
        assertEquals(ScopeLine.Cheapest(total = 856), provinceLine(rank = 1, total = 856))
        assertEquals(ScopeLine.Ranked(rank = 66, total = 856), provinceLine(rank = 66, total = 856))
        assertEquals(null, provinceLine(rank = null, total = 856))
    }
}
