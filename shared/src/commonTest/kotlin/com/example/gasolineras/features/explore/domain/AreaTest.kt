package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.utils.GeoCoordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import com.example.gasolineras.core.domain.LocationState

class AreaTest {
    private val sun = LocationState.Available(40.4168, -3.7038)

    @Test
    fun `given no area when computing the center then it is the user`() {
        assertEquals(sun, effectiveCenter(sun, null))
        assertEquals(LocationState.Denied, effectiveCenter(LocationState.Denied, null))
    }

    @Test
    fun `given an area when computing the center then it replaces the user even without permission`() {
        val toledo = GeoCoordinate(39.8628, -4.0273)
        assertEquals(LocationState.Available(39.8628, -4.0273), effectiveCenter(LocationState.Denied, toledo))
    }

    @Test
    fun `given the camera moved when deciding then searching is offered only beyond the threshold`() {
        assertFalse(isNewArea(sun, GeoCoordinate(40.42, -3.70)))      // ~0,4 km
        assertTrue(isNewArea(sun, GeoCoordinate(39.8628, -4.0273)))   // Toledo, ~65 km
        assertTrue(isNewArea(LocationState.Denied, GeoCoordinate(40.0, -3.0)))
    }
}
