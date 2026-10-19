package com.example.gasolineras.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.materialkolor.ktx.toHct
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TemaTest {
    @Test
    fun superficiesSinTinte() {
        listOf(false, true).forEach { oscuro ->
            superficiesNeutras(SEMILLA_HUE, oscuro).values.forEach { c ->
                assertTrue(c.toHct().chroma <= 6.0, "superficie con tinte (oscuro=$oscuro): ${c.toHct().chroma}")
            }
        }
    }

    @Test
    fun contrasteWcagEnClaroYOscuro() {
        listOf(false, true).forEach { oscuro ->
            val sup = superficiesNeutras(SEMILLA_HUE, oscuro)
            val texto = textoSobreSuperficie(SEMILLA_HUE, oscuro) // onSurface / onSurfaceVariant
            sup.forEach { (rol, fondo) ->
                assertTrue(contraste(texto.first, fondo) >= 4.5, "onSurface sobre $rol (oscuro=$oscuro)")
                assertTrue(contraste(texto.second, fondo) >= 4.5, "onSurfaceVariant sobre $rol (oscuro=$oscuro)")
            }
            val p = coloresPrecioPara(SEMILLA_HUE, oscuro)
            assertTrue(contraste(p.onBaratoContainer, p.baratoContainer) >= 4.5)
            assertTrue(contraste(p.onCaroContainer, p.caroContainer) >= 4.5)
            assertTrue(contraste(p.barato, sup.getValue("surfaceContainerLow")) >= 4.5, "ahorro en verde sobre la tarjeta")
        }
    }

    @Test
    fun superficieClaraCasiBlancaYOscuraGrafito() {
        assertEquals(98.0, superficiesNeutras(SEMILLA_HUE, false).getValue("surface").toHct().tone, 1.0)
        assertEquals(6.0, superficiesNeutras(SEMILLA_HUE, true).getValue("surface").toHct().tone, 1.0)
    }

    @Test
    fun preciosConCromaSobrio() {
        listOf(false, true).forEach { oscuro ->
            val p = coloresPrecioPara(SEMILLA_HUE, oscuro)
            listOf(p.barato, p.caro, p.aviso).forEach { c ->
                assertTrue(c.toHct().chroma <= 37.0, "precio demasiado saturado (oscuro=$oscuro): ${c.toHct().chroma}")
            }
        }
    }

    @Test
    fun vidrioLegibleSobreElPeorFondoDeMapa() {
        // Peor caso de mapa: claro = negro y blanco; oscuro = #202020 y blanco.
        listOf(false, true).forEach { oscuro ->
            val vidrio = superficiesNeutras(SEMILLA_HUE, oscuro).getValue("surfaceContainerLowest")
            val (onSurface, onSurfaceVariant) = textoSobreSuperficie(SEMILLA_HUE, oscuro)
            val fondos = if (oscuro) listOf(Color(0xFF202020), Color.White) else listOf(Color.Black, Color.White)
            fondos.forEach { mapa ->
                val mezcla = vidrio.copy(alpha = alfaVidrio(oscuro, false)).compositeOver(mapa)
                assertTrue(contraste(onSurface, mezcla) >= 4.5, "onSurface sobre vidrio (oscuro=$oscuro, mapa=$mapa)")
                assertTrue(contraste(onSurfaceVariant, mezcla) >= 4.5, "onSurfaceVariant sobre vidrio (oscuro=$oscuro, mapa=$mapa)")
            }
        }
    }
}
