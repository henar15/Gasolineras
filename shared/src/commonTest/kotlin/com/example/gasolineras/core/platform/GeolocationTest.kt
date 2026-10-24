package com.example.gasolineras.core.platform

import com.example.gasolineras.core.domain.LocationResult
import kotlin.test.Test
import kotlin.test.assertEquals

class GeolocationTest {

    @Test
    fun `given the user denied the permission when the browser fails then the result is permission denied`() {
        assertEquals(LocationResult.PermissionDenied, geolocationFailure(GEOLOCATION_PERMISSION_DENIED))
    }

    @Test
    fun `given the position cannot be obtained when the browser fails then the result is unavailable`() {
        assertEquals(LocationResult.Unavailable, geolocationFailure(GEOLOCATION_POSITION_UNAVAILABLE))
    }

    @Test
    fun `given the browser timed out when it fails then the result is unavailable`() {
        assertEquals(LocationResult.Unavailable, geolocationFailure(GEOLOCATION_TIMEOUT))
    }

    @Test
    fun `given an unknown error code when the browser fails then the result is unavailable`() {
        // GIVEN codes the specification does not define
        val codes = listOf(0, 4, 99)

        // WHEN
        val results = codes.map(::geolocationFailure).toSet()

        // THEN
        assertEquals(setOf<LocationResult>(LocationResult.Unavailable), results)
    }
}
