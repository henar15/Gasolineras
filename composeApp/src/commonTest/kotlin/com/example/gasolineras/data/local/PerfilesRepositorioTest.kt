package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.TipoVehiculo
import com.example.gasolineras.domain.model.Vehiculo
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.writeString
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PerfilesRepositorioTest {
    private fun dirNuevo(): String =
        Path(SystemTemporaryDirectory, "perfiles-test-${Random.nextLong()}").also {
            SystemFileSystem.createDirectories(it)
        }.toString()

    private fun escribir(dir: String, nombre: String, texto: String) {
        SystemFileSystem.sink(Path(dir, nombre)).buffered().use { it.writeString(texto) }
    }

    private fun existe(dir: String, nombre: String): Boolean = SystemFileSystem.exists(Path(dir, nombre))

    @Test
    fun sinFicheroMigraElCocheDeAjustes() {
        val dir = dirNuevo()
        val repo = PerfilesRepositorio(dir, cocheHeredado = Vehiculo(litrosDeposito = 60), nuevoId = { "id1" })
        val p = repo.perfiles.value
        assertEquals(1, p.lista.size)
        assertEquals("Mi coche", p.activo.nombre)
        assertEquals(60, p.activo.vehiculo.litrosDeposito)
    }

    @Test
    fun crearActivarActualizarYReleer() {
        val dir = dirNuevo()
        var n = 0
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "id${n++}" })
        val furgo = repo.crear("Furgo", TipoVehiculo.FURGONETA, Vehiculo(litrosDeposito = 80), PreferenciasBusqueda(Combustible.GASOLEO_A))
        repo.activar(furgo)
        repo.actualizar(repo.perfiles.value.activo.copy(nombre = "Furgo curro"))
        val releido = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "zz" }).perfiles.value
        assertEquals(2, releido.lista.size)
        assertEquals(furgo, releido.activoId)
        assertEquals("Furgo curro", releido.activo.nombre)
    }

    @Test
    fun noSePuedeBorrarElUltimo() {
        val repo = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "solo" })
        assertFalse(repo.borrar("solo"))
        assertEquals(1, repo.perfiles.value.lista.size)
    }

    @Test
    fun borrarElActivoActivaElPrimero() {
        var n = 0
        val repo = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "p${n++}" })
        val otro = repo.crear("Otro", TipoVehiculo.COCHE, Vehiculo(), PreferenciasBusqueda(Combustible.GASOLINA_95_E5))
        repo.activar(otro)
        assertTrue(repo.borrar(otro))
        assertEquals("p0", repo.perfiles.value.activoId)
    }

    @Test
    fun jsonCorruptoSeApartaYSeEmpiezaDeCero() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json", "{esto no es json")
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" })
        assertEquals(1, repo.perfiles.value.lista.size)
        assertTrue(existe(dir, "perfiles.json.corrupto"))
    }

    @Test
    fun nombreSeRecortaYLimita() {
        var n = 0
        val repo = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "q${n++}" })
        val id = repo.crear("   " + "x".repeat(40) + "  ", TipoVehiculo.COCHE, Vehiculo(), PreferenciasBusqueda(Combustible.GLP))
        assertEquals(24, repo.perfiles.value.lista.first { it.id == id }.nombre.length)
    }
}
