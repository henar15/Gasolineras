package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PriceGroupsTest {
    private fun item(id: String, price: Double, closed: Boolean = false) =
        StationItem(testStation(id = id), price, distanceKm = id.toDoubleOrNull(), closed = closed)

    private fun items(vararg prices: Double, closedFrom: Int = Int.MAX_VALUE) =
        prices.mapIndexed { i, p -> item((i + 1).toString(), p, closed = i >= closedFrom) }

    @Test
    fun `given nine tied then three tied when sorted by price then two groups are returned`() {
        val prices = DoubleArray(9) { 1.599 } + DoubleArray(3) { 1.619 }
        val groups = priceGroups(items(*prices), SortOrder.PRICE)
        assertEquals(listOf(PriceGroup(0, 9, 1.599), PriceGroup(9, 3, 1.619)), groups)
    }

    @Test
    fun `given a price without a tie when grouping then it gets no group`() {
        val groups = priceGroups(items(1.599, 1.599, 1.609, 1.619), SortOrder.PRICE)
        assertEquals(listOf(PriceGroup(0, 2, 1.599)), groups)
    }

    @Test
    fun `given the best order when grouping then there are no groups`() {
        assertTrue(priceGroups(items(1.599, 1.599, 1.599), SortOrder.BEST).isEmpty())
    }

    @Test
    fun `given two separate runs at the same price when sorted by distance then both are groups`() {
        val groups = priceGroups(items(1.599, 1.599, 1.700, 1.599, 1.599), SortOrder.DISTANCE)
        assertEquals(listOf(PriceGroup(0, 2, 1.599), PriceGroup(3, 2, 1.599)), groups)
    }

    @Test
    fun `given an open and a closed station at the same price when grouping then they are not joined`() {
        val groups = priceGroups(items(1.599, 1.599, 1.599, 1.599, closedFrom = 2), SortOrder.PRICE)
        assertEquals(listOf(PriceGroup(0, 2, 1.599), PriceGroup(2, 2, 1.599)), groups)
    }

    @Test
    fun `given prices that differ below a thousandth when grouping then they tie`() {
        val groups = priceGroups(items(1.5990000001, 1.599), SortOrder.PRICE)
        assertEquals(listOf(PriceGroup(0, 2, 1.599)), groups.map { it.copy(price = 1.599) })
    }

    @Test
    fun `given an empty list when grouping then there are no groups`() {
        assertTrue(priceGroups(emptyList(), SortOrder.PRICE).isEmpty())
    }
}
