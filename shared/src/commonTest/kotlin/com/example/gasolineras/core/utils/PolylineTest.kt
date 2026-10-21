package com.example.gasolineras.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class PolylineTest {

    @Test
    fun `given the Google example polyline when decoding then the points match`() {
        val points = decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, points.size)
        assertEquals(38.5, points[0].lat, 1e-5)
        assertEquals(-120.2, points[0].lon, 1e-5)
        assertEquals(40.7, points[1].lat, 1e-5)
        assertEquals(-126.453, points[2].lon, 1e-5)
    }
}
