package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.ZonePosition
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The detail says where the station stands among the stations loaded nearby: the same zone the list uses. */
class NearbyPositionTest {
    private fun item(id: String, price: Double) = StationItem(testStation(id = id), price, distanceKm = 1.0)

    private val nearby = listOf(item("a", 1.50), item("b", 1.50), item("c", 1.60), item("d", 1.70))

    @Test
    fun `given a station tied at the lowest nearby price when placing it then it is the cheapest with one tie`() {
        // WHEN
        val position = nearbyPosition("b", FuelType.GASOLINE_95_E5, 1.50, nearby, explored = FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(ZonePosition(rank = 1, total = 4, tiedWith = 1, word = PriceWord.CHEAPEST), position)
    }

    @Test
    fun `given another fuel than the explored one when placing the station then there is no nearby position`() {
        assertNull(nearbyPosition("c", FuelType.DIESEL_A, 1.60, nearby, explored = FuelType.GASOLINE_95_E5))
    }

    @Test
    fun `given a station not loaded nearby when placing it then there is no nearby position`() {
        assertNull(nearbyPosition("far", FuelType.GASOLINE_95_E5, 1.40, nearby, explored = FuelType.GASOLINE_95_E5))
    }

    @Test
    fun `given no price when placing the station then there is no nearby position`() {
        assertNull(nearbyPosition("a", FuelType.GASOLINE_95_E5, null, nearby, explored = FuelType.GASOLINE_95_E5))
    }
}
