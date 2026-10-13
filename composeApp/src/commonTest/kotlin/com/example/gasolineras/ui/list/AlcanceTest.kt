package com.example.gasolineras.ui.list

import com.example.gasolineras.data.repository.Alcance
import com.example.gasolineras.domain.util.provinciasEnRadio
import com.example.gasolineras.ui.format.formatoTitulo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlcanceTest {

    @Test
    fun avilaCentroCon10KmPideAvilaYComoMuchoUnaVecina() {
        // Los recuadros son rectangulos: el de Segovia llega hasta Avila capital. Es un superconjunto
        // a proposito (mejor una provincia de mas que perder gasolineras junto a una frontera).
        val ids = provinciasEnRadio(40.6565, -4.6818, 10.0)
        assertTrue("05" in ids && ids.size <= 2, "obtenido: $ids")
    }

    @Test
    fun madridCon50KmIncluyeLasVecinas() {
        val ids = provinciasEnRadio(40.4168, -3.7038, 50.0)
        // Madrid, Guadalajara, Toledo y Segovia quedan a menos de 50 km de Sol.
        assertTrue(ids.containsAll(setOf("28", "19", "45", "40")), "obtenido: $ids")
        assertTrue("08" !in ids, "Barcelona no deberia entrar: $ids")
    }

    @Test
    fun esperandoUbicacionNoSeCargaNada() {
        assertNull(calcularAlcance(EstadoUbicacion.Solicitando, 10, ""))
    }

    @Test
    fun conBusquedaOSinUbicacionSeCargaTodaEspana() {
        val madrid = EstadoUbicacion.Disponible(40.4168, -3.7038)
        assertEquals(Alcance.Todas, calcularAlcance(madrid, 10, "Burgos"))
        assertEquals(Alcance.Todas, calcularAlcance(EstadoUbicacion.Denegada, 10, ""))
        assertEquals(Alcance.Todas, calcularAlcance(madrid, null, ""))
    }

    @Test
    fun fueraDeEspanaSeCaeATodas() {
        assertEquals(Alcance.Todas, calcularAlcance(EstadoUbicacion.Disponible(48.85, 2.35), 10, ""))
    }

    @Test
    fun formatoTituloRespetaCodigosYArticulos() {
        assertEquals("Avda. de la Democracia, 15", "AVDA. DE LA DEMOCRACIA, 15".formatoTitulo())
        assertEquals("Carretera N-403 Km 5", "CARRETERA N-403 KM 5".formatoTitulo())
        assertEquals("Benito Km. SN", "BENITO KM. SN".formatoTitulo())
        assertEquals("Calle Mayor S/N", "CALLE MAYOR S/N".formatoTitulo())
        assertEquals("Las Palmas", "PALMAS (LAS)".formatoTitulo())
        assertEquals("Calle los Maceros, SN", "CALLE LOS MACEROS, SN".formatoTitulo())
        assertEquals("Esquina C/Doctor Fleming", "ESQUINA C/DOCTOR FLEMING".formatoTitulo())
    }
}
