package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Repostaje
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CosteRealTest {
    private fun rep(litros: Double) = Repostaje(id = litros.toLong(), fechaMs = 0, combustible = Combustible.GASOLINA_95_E5, litros = litros, precioLitro = 1.7)

    @Test
    fun litrosTipicosSinRepostajesSuficientesUsaElSetentaPorCiento() {
        assertEquals(35.0, litrosTipicos(emptyList(), deposito = 50), 1e-9)
        assertEquals(35.0, litrosTipicos(listOf(rep(20.0)), deposito = 50), 1e-9)
    }

    @Test
    fun litrosTipicosConDosOMasEsLaMedia() {
        assertEquals(30.0, litrosTipicos(listOf(rep(20.0), rep(40.0)), deposito = 50), 1e-9)
    }

    @Test
    fun costeRealSumaRepostajeYDesvioPorCarretera() {
        // 1,70 × 35 + 1,70 × 6/100 × 2 km × 2 × 1,3 = 59,5 + 0,5304
        assertEquals(60.0304, costeReal(precio = 1.70, distanciaKm = 2.0, litros = 35.0, consumoL100 = 6.0), 1e-4)
    }

    @Test
    fun ahorroSoloSiSuperaDiezCentimos() {
        assertNull(ahorroFrente(referencia = 60.00, coste = 59.95))
        assertEquals(2.10, ahorroFrente(referencia = 60.00, coste = 57.90)!!, 1e-9)
        assertEquals(-0.80, ahorroFrente(referencia = 60.00, coste = 60.80)!!, 1e-9)
    }

    @Test
    fun lejanaPorUnCentimoNoCompensa() {
        val cercana = costeReal(1.700, 0.5, 35.0, 6.0)
        val lejana = costeReal(1.690, 9.8, 35.0, 6.0)
        assertTrue(lejana > cercana, "a 9,8 km por 1 céntimo debe salir más cara")
    }
}
