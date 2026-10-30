package com.example.gasolineras.features.route.ui.components

import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.features.route.domain.RouteStretch
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals

class RouteListEntriesTest {

    private fun at(id: String, km: Double) = RouteStation(testStation(id = id), 1.5, km, detourKm = 0.0)

    @Test
    fun `given a stretch a gap and another stretch when flattening then each heading goes before its stations`() {
        // GIVEN
        val a = at("a", 10.0)
        val b = at("b", 15.0)
        val c = at("c", 200.0)
        val first = RouteStretch.Priced(0.0, 15.0, PriceLevel.CHEAP, listOf(a, b), 1.5)
        val gap = RouteStretch.NoStation(15.0, 200.0)
        val last = RouteStretch.Priced(200.0, 210.0, PriceLevel.EXPENSIVE, listOf(c), 1.5)

        // WHEN
        val entries = routeListEntries(listOf(first, gap, last))

        // THEN
        assertEquals(
            listOf(
                RouteListEntry.Heading(first, "stretch-0"),
                RouteListEntry.Stop(a, PriceLevel.CHEAP),
                RouteListEntry.Stop(b, PriceLevel.CHEAP),
                RouteListEntry.Gap(gap, "gap-1"),
                RouteListEntry.Heading(last, "stretch-2"),
                RouteListEntry.Stop(c, PriceLevel.EXPENSIVE)
            ),
            entries
        )
    }

    @Test
    fun `given a station when asking its key then it matches the key of its line`() {
        assertEquals(stopKey("a"), RouteListEntry.Stop(at("a", 1.0), PriceLevel.NORMAL).key)
    }
}
