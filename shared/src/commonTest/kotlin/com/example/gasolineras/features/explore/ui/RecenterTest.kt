package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.domain.LocationState
import kotlin.test.Test
import kotlin.test.assertEquals

class RecenterTest {

    private val madrid = LocationState.Available(40.4168, -3.7038)
    private val toledo = GeoCoordinate(39.8628, -4.0273)

    @Test
    fun `given a map when deciding the location button then it is shown whatever the location`() {
        // GIVEN
        val locations = listOf(LocationState.Denied, LocationState.Unknown, madrid)

        // WHEN
        val shown = locations.map {
            recenterShown(showMap = true, location = it, area = null, detailFillsPanel = false)
        }

        // THEN
        assertEquals(listOf(true, true, true), shown)
    }

    @Test
    fun `given no map and the user's location without a chosen area when deciding the location button then it is hidden`() {
        // GIVEN / WHEN
        val shown = recenterShown(showMap = false, location = madrid, area = null, detailFillsPanel = false)

        // THEN
        assertEquals(false, shown)
    }

    @Test
    fun `given no map and the user's location and a chosen area when deciding the location button then it is shown`() {
        // GIVEN / WHEN
        val shown = recenterShown(showMap = false, location = madrid, area = toledo, detailFillsPanel = false)

        // THEN
        assertEquals(true, shown)
    }

    @Test
    fun `given no map and the location denied when deciding the location button then it is hidden`() {
        // GIVEN / WHEN
        val shown = recenterShown(showMap = false, location = LocationState.Denied, area = toledo, detailFillsPanel = false)

        // THEN
        assertEquals(false, shown)
    }

    @Test
    fun `given no map and the detail filling the panel when deciding the location button then it is hidden`() {
        // GIVEN / WHEN
        val shown = recenterShown(showMap = false, location = madrid, area = toledo, detailFillsPanel = true)

        // THEN
        assertEquals(false, shown)
    }
}
