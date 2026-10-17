package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.Vehiculo
import kotlin.test.Test
import kotlin.test.assertEquals

class CambioPerfilTest {
    private val golf = PerfilCoche(
        id = "a", nombre = "Golf", vehiculo = Vehiculo(litrosDeposito = 50),
        busqueda = PreferenciasBusqueda(Combustible.GASOLEO_A, Orden.PRECIO, 10, emptySet())
    )

    @Test
    fun sinPerfilAplicadoSeAplica() {
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(null, golf))
    }

    @Test
    fun otroPerfilSeAplica() {
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, golf.copy(id = "b")))
    }

    @Test
    fun cambiarLasPreferenciasLasAplica() {
        val otro = golf.copy(busqueda = golf.busqueda.copy(orden = Orden.DISTANCIA))
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, otro))
    }

    @Test
    fun cambiarSoloElCocheNoTocaLosFiltros() {
        val otro = golf.copy(vehiculo = golf.vehiculo.copy(litrosDeposito = 60))
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, otro))
    }

    @Test
    fun elMismoPerfilReemitidoNoHaceNada() {
        // Rotar relanza el efecto con una copia igual; renombrar tampoco afecta a Explorar.
        assertEquals(CambioPerfil.NINGUNO, cambioDePerfil(golf, golf.copy()))
        assertEquals(CambioPerfil.NINGUNO, cambioDePerfil(golf, golf.copy(nombre = "Mi Golf")))
    }
}
