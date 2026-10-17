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
    /** Lo que el usuario tiene puesto ahora en Explorar (distinto del perfil salvo que se diga). */
    private val explorando = PreferenciasBusqueda(Combustible.GASOLINA_95_E5, Orden.DISTANCIA, 25, setOf("REPSOL"))

    @Test
    fun sinPerfilAplicadoSeAplica() {
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(null, golf, explorando))
        // Arranque en frio: aunque los filtros coincidan, hay que aplicar (coche, texto y zona).
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(null, golf, golf.busqueda))
    }

    @Test
    fun otroPerfilSeAplica() {
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, golf.copy(id = "b"), explorando))
    }

    @Test
    fun cambiarLasPreferenciasLasAplica() {
        val otro = golf.copy(busqueda = golf.busqueda.copy(orden = Orden.DISTANCIA))
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, otro, explorando))
    }

    @Test
    fun cambiarSoloElCocheNoTocaLosFiltros() {
        val otro = golf.copy(vehiculo = golf.vehiculo.copy(litrosDeposito = 60))
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, otro, explorando))
    }

    @Test
    fun guardarEnElActualConLosFiltrosIgualesNoBorraLaExploracion() {
        val guardado = golf.copy(busqueda = explorando)
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, guardado, explorando))
    }

    @Test
    fun perfilNuevoConLaBusquedaActualNoBorraLaExploracion() {
        val nuevo = golf.copy(id = "b", nombre = "Nuevo", busqueda = explorando)
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, nuevo, explorando))
    }

    @Test
    fun elMismoPerfilReemitidoNoHaceNada() {
        // Rotar relanza el efecto con una copia igual; renombrar tampoco afecta a Explorar.
        assertEquals(CambioPerfil.NINGUNO, cambioDePerfil(golf, golf.copy(), explorando))
        assertEquals(CambioPerfil.NINGUNO, cambioDePerfil(golf, golf.copy(nombre = "Mi Golf"), explorando))
    }
}
