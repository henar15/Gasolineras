package com.example.gasolineras.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LlenadoTest {
    @Test
    fun costeDepositoMultiplicaPrecioPorLitros() {
        assertEquals(82.95, costeDeposito(precio = 1.659, litros = 50)!!, 0.001)
    }

    @Test
    fun sinDepositoNoHayCoste() {
        assertNull(costeDeposito(precio = 1.659, litros = 0))
    }

    @Test
    fun elAhorroSoloSeMuestraDesdeTresCentimos() {
        assertNull(ahorroVisible(precio = 1.70, media = 1.72, muestras = 10))      // 0,02
        assertEquals(0.08, ahorroVisible(precio = 1.70, media = 1.78, muestras = 10)!!, 1e-9)
        assertNull(ahorroVisible(precio = 1.70, media = 1.78, muestras = 2))       // media poco fiable
        assertNull(ahorroVisible(precio = 1.80, media = 1.78, muestras = 10))      // más cara
    }
}
