package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Repostaje
import com.example.gasolineras.domain.model.Vehiculo
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConsumoYBifuelTest {

    private fun r(km: Int?, litros: Double, lleno: Boolean = true, c: Combustible = Combustible.GLP, precio: Double = 1.0) =
        Repostaje(id = km?.toLong() ?: 0, fechaMs = 0, combustible = c, litros = litros, precioLitro = precio,
            kmCuentakilometros = km, lleno = lleno)
    @Test
    fun autonomiaEstimadaCalculaKmTeoricosConDepositoYConsumo() {
        val v = Vehiculo(litrosDeposito = 50, consumoL100 = 6.5)
        val km = autonomiaEstimadaKm(v.litrosDeposito, v.consumoL100)
        assertEquals(769, km)
        assertEquals(0, autonomiaEstimadaKm(0, 6.5))
        assertEquals(0, autonomiaEstimadaKm(50, 0.0))
        assertEquals(0, autonomiaEstimadaKm(-10, 6.5))
    }

    @Test
    fun consumoLlenoALleno() {
        val lista = listOf(
            r(1000, 30.0),
            r(1300, 10.0, lleno = false),
            r(1500, 25.0), // 35 L en 500 km
            r(1900, 30.0, c = Combustible.GASOLINA_95_E5) // otro combustible: no cuenta
        )
        val c = consumoReal(lista, Combustible.GLP)!!
        assertEquals(7.0, c.l100, 1e-9)
        assertEquals(500, c.km)
    }

    @Test
    fun sinDosLlenadosNoHayConsumo() {
        assertNull(consumoReal(listOf(r(1000, 30.0), r(1200, 10.0, lleno = false)), Combustible.GLP))
        assertNull(consumoReal(listOf(r(null, 30.0), r(null, 30.0)), Combustible.GLP))
    }

    @Test
    fun costePor100KmIgnoraElPrimero() {
        val lista = listOf(r(1000, 40.0, precio = 1.0), r(1500, 35.0, precio = 1.0), r(2000, 30.0, precio = 1.5))
        // (35 + 45) euros en 1000 km
        assertEquals(8.0, costePor100Km(lista)!!, 1e-9)
    }

    @Test
    fun gastoPorMesAgrupaYOrdena() {
        val zona = TimeZone.UTC
        fun en(fecha: LocalDate, importe: Double) =
            Repostaje(0, fecha.atStartOfDayIn(zona).toEpochMilliseconds(), Combustible.GLP, importe, 1.0)
        val meses = gastoPorMes(
            listOf(en(LocalDate(2026, 9, 3), 20.0), en(LocalDate(2026, 10, 1), 30.0), en(LocalDate(2026, 9, 20), 25.0)),
            zona
        )
        assertEquals(listOf(10, 9), meses.map { it.mes })
        assertEquals(45.0, meses[1].importe, 1e-9)
    }

    @Test
    fun mejorDiaDetectaElLunesBarato() {
        val lunes = LocalDate(2026, 9, 7)
        val precios = (0 until 21).map { i ->
            val fecha = lunes.plus(DatePeriod(days = i))
            fecha to if (fecha.dayOfWeek == DayOfWeek.MONDAY) 1.40 else 1.47
        }
        val diferencias = diferenciaPorDiaSemana(precios)
        assertEquals(DayOfWeek.MONDAY, diferencias.minByOrNull { it.value }!!.key)
        assertTrue(diferencias.getValue(DayOfWeek.MONDAY) < -0.05)
    }

    @Test
    fun mejorDiaSinDatosSuficientes() {
        assertTrue(diferenciaPorDiaSemana(listOf(LocalDate(2026, 9, 7) to 1.4)).isEmpty())
    }

    @Test
    fun glpCompensaConLosPreciosHabituales() {
        val c = compararBifuel(
            precioPrincipal = 1.50, consumoPrincipal = 6.0, distanciaPrincipalKm = 0.0, autonomiaPrincipalKm = 800.0,
            precioGlp = 0.90, consumoGlp = 7.5, distanciaGlpKm = 0.0, autonomiaGlpKm = 400.0,
            kmTrayecto = 300.0
        )
        assertEquals(9.0, c.costePrincipal100, 1e-9)
        assertEquals(6.75, c.costeGlp100, 1e-9)
        assertEquals(CombustibleBifuel.GLP, c.conviene)
        assertEquals(1.20, c.precioGlpLimite, 1e-9)
        assertEquals(6.75, c.ahorroTrayecto, 1e-9)
    }

    @Test
    fun elDesvioALaGlpPenaliza() {
        val cerca = compararBifuel(1.5, 6.0, 0.0, 800.0, 0.9, 7.5, 0.0, 400.0, 100.0)
        val lejos = compararBifuel(1.5, 6.0, 0.0, 800.0, 0.9, 7.5, 40.0, 400.0, 100.0)
        assertTrue(lejos.costeGlp100 > cerca.costeGlp100)
        // 80 km de ida y vuelta repartidos en 400 km: +20 %.
        assertEquals(cerca.costeGlp100 * 1.2, lejos.costeGlp100, 1e-9)
    }

    @Test
    fun dieselDualFuelSumaGasoleoYGlp() {
        // Diesel a 1,45 gastando 6 L; en modo GLP: 4,5 L de gasoleo + 3 L de GLP a 0,90.
        val c = compararBifuel(1.45, 6.0, 0.0, 900.0, 0.90, 3.0, 0.0, 1000.0, 100.0, consumoPrincipalEnModoGlp = 4.5)
        assertEquals(8.70, c.costePrincipal100, 1e-9)
        assertEquals(6.525 + 2.70, c.costeGlp100, 1e-9)
        // 9,225 frente a 8,70: con estos precios el dual-fuel no compensa.
        assertEquals(CombustibleBifuel.PRINCIPAL, c.conviene)
        // Ahorra 1,5 L de gasoleo (2,175 EUR) con 3 L de GLP: compensa por debajo de 0,725 EUR/L.
        assertEquals(0.725, c.precioGlpLimite, 1e-9)
    }

    @Test
    fun dualFuelConSustitucionPorEnergiaSaleMasBarato() {
        // Caso real: diesel A a 1,792, GLP a 1,099, 6,5 L/100 km y el GLP sustituye un 30 %.
        val v = Vehiculo(consumoL100 = 6.5, bifuelGlp = true, combustibleBase = Combustible.GASOLEO_A)
        assertEquals(4.55, v.baseEnModoGlpL100, 1e-9)
        assertEquals(2.73, v.glpL100, 1e-9) // 1,95 L de gasoleo sustituidos x 1,4
        val c = compararBifuel(
            precioPrincipal = 1.792, consumoPrincipal = v.consumoL100, distanciaPrincipalKm = 0.0,
            autonomiaPrincipalKm = 900.0, precioGlp = 1.099, consumoGlp = v.glpL100, distanciaGlpKm = 0.0,
            autonomiaGlpKm = v.autonomiaGlpKm, kmTrayecto = 100.0, consumoPrincipalEnModoGlp = v.baseEnModoGlpL100
        )
        assertEquals(CombustibleBifuel.GLP, c.conviene)
        assertEquals(11.648, c.costePrincipal100, 1e-9)
        assertEquals(4.55 * 1.792 + 2.73 * 1.099, c.costeGlp100, 1e-9)
        // Compensa mientras el GLP este por debajo de 1,792 / 1,4 = 1,28 EUR/L.
        assertEquals(1.28, c.precioGlpLimite, 1e-9)
    }

    @Test
    fun gasolinaBifuelNoGastaGasolinaEnModoGlp() {
        val v = Vehiculo(consumoL100 = 6.5, bifuelGlp = true, consumoGlpL100 = 9.0)
        assertEquals(0.0, v.baseEnModoGlpL100)
        assertEquals(9.0, v.glpL100)
    }
}
