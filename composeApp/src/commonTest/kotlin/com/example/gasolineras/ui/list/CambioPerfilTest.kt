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
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(null, golf, null))
        // Arranque en frio: aunque haya una marca que coincida, hay que aplicar (coche, texto y zona).
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(null, golf, GuardadoPendiente(golf.id, golf.busqueda)))
    }

    @Test
    fun otroPerfilSeAplica() {
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, golf.copy(id = "b", busqueda = explorando), null))
    }

    @Test
    fun otroPerfilConLasMismasPreferenciasTambienSeAplica() {
        // Elegir otro coche con los valores por defecto debe limpiar texto y zona y cerrar la ficha.
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, golf.copy(id = "b"), null))
    }

    @Test
    fun cambiarLasPreferenciasDesdeElEditorLasAplica() {
        val otro = golf.copy(busqueda = golf.busqueda.copy(orden = Orden.DISTANCIA))
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, otro, null))
    }

    @Test
    fun cambiarSoloElCocheNoTocaLosFiltros() {
        val otro = golf.copy(vehiculo = golf.vehiculo.copy(litrosDeposito = 60))
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, otro, null))
    }

    @Test
    fun guardarEnElActualNoBorraLaExploracion() {
        val guardado = golf.copy(busqueda = explorando)
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, guardado, GuardadoPendiente("a", explorando)))
    }

    @Test
    fun guardarEnOtroNoBorraLaExploracion() {
        val otro = golf.copy(id = "b", busqueda = explorando)
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, otro, GuardadoPendiente("b", explorando)))
    }

    @Test
    fun perfilNuevoConLaBusquedaActualNoBorraLaExploracion() {
        val nuevo = golf.copy(id = "b", nombre = "Nuevo", busqueda = explorando)
        // El id lo genera el repositorio: la marca sin id casa con cualquier perfil distinto del aplicado.
        assertEquals(CambioPerfil.SOLO_VEHICULO, cambioDePerfil(golf, nuevo, GuardadoPendiente(null, explorando)))
    }

    @Test
    fun unaMarcaQueNoCasaNoEvitaAplicar() {
        val otro = golf.copy(id = "b", busqueda = explorando)
        // Otro id, otra busqueda o una marca sin id para el mismo perfil: se aplica.
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, otro, GuardadoPendiente("c", explorando)))
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, otro, GuardadoPendiente("b", golf.busqueda)))
        val mismo = golf.copy(busqueda = explorando)
        assertEquals(CambioPerfil.APLICAR, cambioDePerfil(golf, mismo, GuardadoPendiente(null, explorando)))
    }

    @Test
    fun elMismoPerfilReemitidoNoHaceNada() {
        // Rotar relanza el efecto con una copia igual; renombrar tampoco afecta a Explorar.
        assertEquals(CambioPerfil.NINGUNO, cambioDePerfil(golf, golf.copy(), null))
        assertEquals(CambioPerfil.NINGUNO, cambioDePerfil(golf, golf.copy(nombre = "Mi Golf"), null))
    }
}
