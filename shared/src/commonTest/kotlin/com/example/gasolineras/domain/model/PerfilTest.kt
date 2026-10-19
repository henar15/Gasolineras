package com.example.gasolineras.domain.model

import com.example.gasolineras.ui.list.Filters
import com.example.gasolineras.ui.list.SortOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileTest {
    private val golf = VehicleProfile(
        id = "a", name = "Golf", vehicle = Vehicle(tankLiters = 50),
        search = SearchPreferences(FuelType.DIESEL_A, SortOrder.PRICE, 10, emptySet())
    )
    private val golfFilters = Filters(fuel = FuelType.DIESEL_A, sortOrder = SortOrder.PRICE, radiusKm = 10)

    @Test
    fun `given filters equal to the profile when comparing then it is not modified`() {
        assertFalse(isModified(golf, golfFilters))
    }

    @Test
    fun `given a changed fuel or order or radius or brands when comparing then it counts as a change`() {
        assertTrue(isModified(golf, golfFilters.copy(fuel = FuelType.GASOLINE_95_E5)))
        assertTrue(isModified(golf, golfFilters.copy(sortOrder = SortOrder.DISTANCE)))
        assertTrue(isModified(golf, golfFilters.copy(radiusKm = null)))
        assertTrue(isModified(golf, golfFilters.copy(brands = setOf("REPSOL"))))
    }

    @Test
    fun `given a changed text or max price or 24h flag when comparing then it does not count as a change`() {
        assertFalse(isModified(golf, golfFilters.copy(search = "toledo", maxPrice = 1.7, only24h = true)))
    }

    @Test
    fun `given the current filters when extracting preferences then they match`() {
        assertEquals(
            SearchPreferences(FuelType.LPG, SortOrder.DISTANCE, null, setOf("REPSOL")),
            preferencesOf(Filters(fuel = FuelType.LPG, sortOrder = SortOrder.DISTANCE, radiusKm = null, brands = setOf("REPSOL")))
        )
    }

    @Test
    fun `given a saved car when building the initial profile then it uses that car and its fuel`() {
        val v = Vehicle(tankLiters = 60, baseFuel = FuelType.DIESEL_A)
        val p = initialProfile(v, id = "x")
        assertEquals("Mi coche", p.name)
        assertEquals(v, p.vehicle)
        assertEquals(FuelType.DIESEL_A, p.search.fuel)
    }

    @Test
    fun `given the app in the background when returning then the profile is restored only after five minutes`() {
        assertFalse(shouldReturnToProfile(exitMs = 0, nowMs = 4 * 60_000))
        assertTrue(shouldReturnToProfile(exitMs = 0, nowMs = 5 * 60_000))
        assertFalse(shouldReturnToProfile(exitMs = null, nowMs = 99 * 60_000)) // nunca salió
    }
}
