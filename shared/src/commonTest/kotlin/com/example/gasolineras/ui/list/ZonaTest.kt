package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.util.PuntoGeo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZonaTest {
    private val sol = EstadoUbicacion.Disponible(40.4168, -3.7038)

    @Test
    fun sinZonaElCentroEsElUsuario() {
        assertEquals(sol, centroEfectivo(sol, null))
        assertEquals(EstadoUbicacion.Denegada, centroEfectivo(EstadoUbicacion.Denegada, null))
    }

    @Test
    fun laZonaSustituyeAlUsuarioAunqueNoHayaPermiso() {
        val toledo = PuntoGeo(39.8628, -4.0273)
        assertEquals(EstadoUbicacion.Disponible(39.8628, -4.0273), centroEfectivo(EstadoUbicacion.Denegada, toledo))
    }

    @Test
    fun soloSeOfreceBuscarSiLaCamaraSeAlejaMasDelUmbral() {
        assertFalse(esZonaNueva(sol, PuntoGeo(40.42, -3.70)))      // ~0,4 km
        assertTrue(esZonaNueva(sol, PuntoGeo(39.8628, -4.0273)))   // Toledo, ~65 km
        assertTrue(esZonaNueva(EstadoUbicacion.Denegada, PuntoGeo(40.0, -3.0)))
    }
}
