package com.example.gasolineras.ui.format

import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.monogramaMarca
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatosTest {

    @Test
    fun horario24hSeLeeComoAbierto() {
        assertEquals("Abierto 24 h", horarioLegible("L-D: 24H"))
    }

    @Test
    fun horarioPorTramosUnaLineaPorTramo() {
        assertEquals(
            "Lun\u2013Vie  06:00-22:00\nS\u00e1b  07:00-14:00",
            horarioLegible("L-V: 06:00-22:00; S: 07:00-14:00")
        )
    }

    @Test
    fun horarioVacio() {
        assertEquals("Horario no indicado", horarioLegible(" "))
    }

    @Test
    fun fechaCortaQuitaAnoYSegundos() {
        assertEquals("13/10 12:15", fechaCorta("13/10/2026 12:15:03"))
    }

    @Test
    fun precioYDistanciaHablados() {
        assertEquals("1,659 euros por litro", precioHablado(1.659))
        assertEquals("850 metros", distanciaHablada(0.85))
        assertEquals("3,4 kil\u00f3metros", distanciaHablada(3.42))
    }

    @Test
    fun monogramaMarcaExtraeInicialesRepresentativasDeMarca() {
        assertEquals("PL", monogramaMarca("PLENOIL"))
        assertEquals("RP", monogramaMarca("REPSOL"))
        assertEquals("CE", monogramaMarca("CEPSA"))
        assertEquals("CE", monogramaMarca("MOEVE"))
        assertEquals("BA", monogramaMarca("BALLENOIL"))
        assertEquals("BP", monogramaMarca("BP"))
        assertEquals("SH", monogramaMarca("SHELL"))
        assertEquals("GA", monogramaMarca("GALP"))
        assertEquals("PX", monogramaMarca("PETROPRIX"))
        assertEquals("CA", monogramaMarca("CARREFOUR"))
        assertEquals("AS", monogramaMarca("A"))
        assertEquals("GS", monogramaMarca("   "))
    }

    @Test
    fun deducirLitrosCalculaVolumenConImporteYPrecio() {
        val litros = deducirLitros(importe = 50.0, precioLitro = 1.389)
        assertEquals(36.00, litros, 0.01)
        assertEquals(0.0, deducirLitros(0.0, 1.389), 1e-9)
        assertEquals(0.0, deducirLitros(50.0, 0.0), 1e-9)
        assertEquals(0.0, deducirLitros(-10.0, 1.389), 1e-9)
    }

    @Test
    fun resumenResultadosConcuerdaEnNumeroYUsaMiles() {
        assertEquals("Sin gasolineras cerca", resumenResultados(0, AmbitoResumen.CERCA))
        assertEquals("1 gasolinera cerca", resumenResultados(1, AmbitoResumen.CERCA))
        assertEquals("23 gasolineras en esta zona", resumenResultados(23, AmbitoResumen.ZONA))
        assertEquals("12.034 gasolineras en España", resumenResultados(12034, AmbitoResumen.ESPANA))
    }

    @Test
    fun aperturaCortaCabeEnLaTarjeta() {
        assertEquals("24 h", textoAperturaCorto(EstadoApertura.Abierta24h))
        assertEquals("Cierra 22:00", textoAperturaCorto(EstadoApertura.Abierta(cierraMin = 22 * 60)))
        assertEquals("Cierra 0:00", textoAperturaCorto(EstadoApertura.Abierta(cierraMin = 24 * 60)))
        assertEquals("Abre 6:30", textoAperturaCorto(EstadoApertura.Cerrada(abreDia = null, abreMin = 6 * 60 + 30)))
        assertEquals("Abre lun 6:00", textoAperturaCorto(EstadoApertura.Cerrada(abreDia = DayOfWeek.MONDAY, abreMin = 6 * 60)))
    }

    @Test
    fun eurosSinDecimalesSiSonMasDeDiez() {
        assertEquals("83 €", formatearEuros(82.95))
        assertEquals("9,50 €", formatearEuros(9.5))
    }
}
