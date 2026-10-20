package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.provincesInRadius
import com.example.gasolineras.core.utils.titleFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.example.gasolineras.core.domain.LocationState

class LoadAreaTest {

    @Test
    fun `given Avila center with 10 km when computing the load area then it asks Avila and at most one neighbor`() {
        // The boxes are rectangles: Segovia's reaches Avila capital. It is a superset on purpose (better one province
        // too many than losing stations next to a border).
        val ids = provincesInRadius(40.6565, -4.6818, 10.0)
        assertTrue("05" in ids && ids.size <= 2, "obtenido: $ids")
    }

    @Test
    fun `given Madrid with 50 km when computing the load area then neighbors are included`() {
        val ids = provincesInRadius(40.4168, -3.7038, 50.0)
        // Madrid, Guadalajara, Toledo and Segovia are less than 50 km from Sol.
        assertTrue(ids.containsAll(setOf("28", "19", "45", "40")), "obtenido: $ids")
        assertTrue("08" !in ids, "Barcelona no deberia entrar: $ids")
    }

    @Test
    fun `given the location is pending when computing the load area then nothing is loaded`() {
        assertNull(computeLoadArea(LocationState.Requesting, 10, ""))
    }

    @Test
    fun `given a search or no location when computing the load area then the whole country loads`() {
        val madrid = LocationState.Available(40.4168, -3.7038)
        assertEquals(LoadArea.All, computeLoadArea(madrid, 10, "Burgos"))
        assertEquals(LoadArea.All, computeLoadArea(LocationState.Denied, 10, ""))
        assertEquals(LoadArea.All, computeLoadArea(madrid, null, ""))
    }

    @Test
    fun `given a location outside Spain when computing the load area then it falls back to all`() {
        assertEquals(LoadArea.All, computeLoadArea(LocationState.Available(48.85, 2.35), 10, ""))
    }

    @Test
    fun `given codes and articles when title-casing then they are respected`() {
        assertEquals("Avda. de la Democracia, 15", "AVDA. DE LA DEMOCRACIA, 15".titleFormat())
        assertEquals("Carretera N-403 Km 5", "CARRETERA N-403 KM 5".titleFormat())
        assertEquals("Benito Km. SN", "BENITO KM. SN".titleFormat())
        assertEquals("Calle Mayor S/N", "CALLE MAYOR S/N".titleFormat())
        assertEquals("Las Palmas", "PALMAS (LAS)".titleFormat())
        assertEquals("Calle los Maceros, SN", "CALLE LOS MACEROS, SN".titleFormat())
        assertEquals("Esquina C/Doctor Fleming", "ESQUINA C/DOCTOR FLEMING".titleFormat())
    }
}
