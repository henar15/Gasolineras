package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.ListadoGasolineras
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CacheEstacionesTest {

    private val dir = Path(SystemTemporaryDirectory, "cache-test-${Random.nextLong()}").also {
        SystemFileSystem.createDirectories(it)
    }
    private var ahora = 1_000_000L
    private val cache = CacheEstaciones(dir.toString()) { ahora }

    @AfterTest
    fun limpiar() {
        SystemFileSystem.list(dir).forEach { SystemFileSystem.delete(it) }
        SystemFileSystem.delete(dir)
    }

    @Test
    fun sinFicherosDevuelveNull() {
        assertNull(cache.leer("prov-28"))
    }

    @Test
    fun guardarYLeerDevuelveLosMismosBytes() {
        cache.guardar("prov-28", byteArrayOf(1, 2, 3))
        val entrada = cache.leer("prov-28")!!
        assertContentEquals(byteArrayOf(1, 2, 3), entrada.datos)
        assertEquals(1_000_000L, entrada.guardadoEnMs)
    }

    @Test
    fun caducaALos30Minutos() {
        cache.guardar("prov-28", byteArrayOf(0))
        val entrada = cache.leer("prov-28")!!
        ahora += 29 * 60 * 1000L
        assertFalse(cache.caducada(entrada))
        ahora += 2 * 60 * 1000L
        assertTrue(cache.caducada(entrada))
    }

    @Test
    fun codecIdaYVueltaConservaPreciosYCoordenadasNulas() {
        val original = ListadoGasolineras(
            fecha = "13/10/2026 10:00:00",
            gasolineras = listOf(
                Gasolinera(
                    id = "1", rotulo = "REPSOL", marca = "REPSOL", direccion = "C/ Mayor 1",
                    codigoPostal = "28001", localidad = "Madrid", municipio = "Madrid", provincia = "MADRID", idProvincia = "28", idMunicipio = "4354", margen = "D",
                    horario = "L-D: 24H", latitud = 40.4, longitud = null,
                    precios = mapOf(Combustible.GASOLEO_A to 1.459, Combustible.ADBLUE to 0.899)
                )
            )
        )
        assertEquals(original, original.aBytesCache().aListado())
    }
}
