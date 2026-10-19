package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.TipoVehiculo
import com.example.gasolineras.ui.list.Orden
import com.example.gasolineras.domain.model.Vehiculo
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlinx.io.writeString
import com.example.gasolineras.platform.moverReemplazando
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
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" }, ahoraMs = { 1234L })
        assertEquals(1, repo.perfiles.value.lista.size)
        assertTrue(existe(dir, "perfiles.json.corrupto-1234"))
    }

    @Test
    fun unCorruptoNuevoNoPisaAlAnterior() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json.corrupto-1", "viejo")
        escribir(dir, "perfiles.json", "{roto")
        PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" }, ahoraMs = { 2L })
        assertTrue(existe(dir, "perfiles.json.corrupto-1"))
        assertTrue(existe(dir, "perfiles.json.corrupto-2"))
    }

    @Test
    fun unPerfilConCombustibleDesconocidoNoTiraLosDemas() {
        val dir = dirNuevo()
        escribir(
            dir, "perfiles.json",
            """{"lista":[""" +
                """{"id":"a","nombre":"Bueno","vehiculo":{},"busqueda":{"combustible":"GASOLEO_A"}},""" +
                """{"id":"b","nombre":"Raro","vehiculo":{},"busqueda":{"combustible":"INVENTADO"}}""" +
                """],"activoId":"b","otraCosa":1}"""
        )
        val p = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" }).perfiles.value
        assertEquals(listOf("a"), p.lista.map { it.id })
        assertEquals("a", p.activoId)
        assertTrue(SystemFileSystem.list(Path(dir)).none { it.name.startsWith("perfiles.json.corrupto") })
    }

    @Test
    fun enumsConValorPorDefectoSeCorrigen() {
        val dir = dirNuevo()
        escribir(
            dir, "perfiles.json",
            """{"lista":[{"id":"a","nombre":"X","tipo":"TRACTOR","vehiculo":{},""" +
                """"busqueda":{"combustible":"GLP","orden":"RARO"}}],"activoId":"a"}"""
        )
        val p = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" }).perfiles.value
        assertEquals(TipoVehiculo.COCHE, p.activo.tipo)
        assertEquals(Combustible.GLP, p.activo.busqueda.combustible)
    }

    @Test
    fun todosLosPerfilesInvalidosCuentaComoCorrupto() {
        val dir = dirNuevo()
        escribir(
            dir, "perfiles.json",
            """{"lista":[{"id":"b","nombre":"Raro","vehiculo":{},"busqueda":{"combustible":"INVENTADO"}}],"activoId":"b"}"""
        )
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" }, ahoraMs = { 7L })
        assertEquals(listOf("n"), repo.perfiles.value.lista.map { it.id })
        assertTrue(existe(dir, "perfiles.json.corrupto-7"))
    }

    @Test
    fun seEscribenLosValoresPorDefecto() {
        val dir = dirNuevo()
        PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "n" })
        val texto = SystemFileSystem.source(Path(dir, "perfiles.json")).buffered().use { it.readString() }
        assertTrue("\"radioKm\"" in texto, texto)
        assertTrue("\"orden\"" in texto, texto)
        assertTrue("\"litrosDeposito\"" in texto, texto)
        assertFalse(existe(dir, "perfiles.json.tmp"))
    }

    @Test
    fun moverReemplazandoSobrescribeElDestino() {
        val dir = dirNuevo()
        escribir(dir, "a", "nuevo")
        escribir(dir, "b", "viejo")
        moverReemplazando(Path(dir, "a").toString(), Path(dir, "b").toString())
        assertFalse(existe(dir, "a"))
        assertEquals("nuevo", SystemFileSystem.source(Path(dir, "b")).buffered().use { it.readString() })
    }

    @Test
    fun nombreSeRecortaYLimita() {
        var n = 0
        val repo = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "q${n++}" })
        val id = repo.crear("   " + "x".repeat(40) + "  ", TipoVehiculo.COCHE, Vehiculo(), PreferenciasBusqueda(Combustible.GLP))
        assertEquals(24, repo.perfiles.value.lista.first { it.id == id }.nombre.length)
    }

    private val jsonVersionUnoConTresOrdenes =
        """{"lista":[""" +
            """{"id":"a","nombre":"A","tipo":"COCHE","vehiculo":{},"busqueda":{"combustible":"GASOLEO_A","orden":"EQUILIBRADA","radioKm":10,"marcas":[]}},""" +
            """{"id":"b","nombre":"B","tipo":"COCHE","vehiculo":{},"busqueda":{"combustible":"GASOLEO_A","orden":"PRECIO","radioKm":10,"marcas":[]}},""" +
            """{"id":"c","nombre":"C","tipo":"COCHE","vehiculo":{},"busqueda":{"combustible":"GASOLEO_A","orden":"DISTANCIA","radioKm":10,"marcas":[]}}""" +
            """],"activoId":"a"}"""

    @Test
    fun migraOrdenesDeLaVersionUno() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json", jsonVersionUnoConTresOrdenes)
        val p = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "x" }).perfiles.value
        assertEquals(listOf(Orden.MEJOR, Orden.MEJOR, Orden.DISTANCIA), p.lista.map { it.busqueda.orden })
        assertEquals(2, p.version)
    }

    @Test
    fun laMigracionSeGuardaYNoSeRepite() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json", jsonVersionUnoConTresOrdenes)
        val repo = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "x" })
        // El usuario elige Barata a proposito tras la migracion: no debe volver a MEJOR al releer.
        val primero = repo.perfiles.value.lista.first()
        repo.actualizar(primero.copy(busqueda = primero.busqueda.copy(orden = Orden.PRECIO)))
        val releido = PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "x" }).perfiles.value
        assertEquals(Orden.PRECIO, releido.lista.first().busqueda.orden)
    }

    @Test
    fun laMigracionQuedaEscritaEnDisco() {
        val dir = dirNuevo()
        escribir(dir, "perfiles.json", jsonVersionUnoConTresOrdenes)
        PerfilesRepositorio(dir, Vehiculo(), nuevoId = { "x" })
        val texto = SystemFileSystem.source(Path(dir, "perfiles.json")).buffered().use { it.readString() }
        assertTrue("\"version\":2" in texto, texto)
        assertFalse("EQUILIBRADA" in texto, texto)
    }

    @Test
    fun losPerfilesNuevosNacenEnLaVersionDos() {
        val p = PerfilesRepositorio(dirNuevo(), Vehiculo(), nuevoId = { "x" }).perfiles.value
        assertEquals(2, p.version)
        assertEquals(Orden.MEJOR, p.activo.busqueda.orden)
    }

    @Test
    fun jsonNamesLeeEquilibradaComoMejorSinRecurrirAlValorPorDefecto() {
        // Json estricto (sin coerceInputValues): si @JsonNames no valiera para constantes de enum, lanzaria.
        val leido = kotlinx.serialization.json.Json.decodeFromString(Orden.serializer(), "\"EQUILIBRADA\"")
        assertEquals(Orden.MEJOR, leido)
    }
}
