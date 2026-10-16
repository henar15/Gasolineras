package com.example.gasolineras.ui.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.gasolineras.data.local.ModoTema
import com.example.gasolineras.platform.AplicarBarrasDelSistema
import com.materialkolor.Contrast
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.harmonize
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct

/** Semilla de la marca: verde petroleo. MaterialKolor genera en HCT todas las paletas tonales. */
private val SEMILLA = Color(0xFF00696D)

/** Esquinas mas generosas que el M3 base: el caracter "Expressive". */
private val FORMAS = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/** Colores semanticos de precio (barato / caro), con sus contenedores. */
@Immutable
data class ColoresPrecio(
    val barato: Color,
    val onBarato: Color,
    val baratoContainer: Color,
    val onBaratoContainer: Color,
    val caro: Color,
    val onCaro: Color,
    val caroContainer: Color,
    val onCaroContainer: Color,
    val aviso: Color,
    val onAviso: Color,
    val avisoContainer: Color,
    val onAvisoContainer: Color
)

val LocalColoresPrecio = staticCompositionLocalOf<ColoresPrecio> { error("Sin TemaGasolineras") }

/** Tema efectivo de la app (puede no coincidir con el del sistema si el usuario lo fuerza). */
val LocalTemaOscuro = staticCompositionLocalOf { false }

/** Alto contraste: superficies opacas en vez de cristal (ver SuperficieGlass). */
val LocalAltoContraste = staticCompositionLocalOf { false }

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@Composable
fun TemaGasolineras(
    modo: ModoTema = ModoTema.SISTEMA,
    altoContraste: Boolean = false,
    content: @Composable () -> Unit
) {
    val oscuro = when (modo) {
        ModoTema.SISTEMA -> isSystemInDarkTheme()
        ModoTema.CLARO -> false
        ModoTema.OSCURO -> true
    }
    AplicarBarrasDelSistema(oscuro)
    DynamicMaterialExpressiveTheme(
        seedColor = SEMILLA,
        isDark = oscuro,
        style = PaletteStyle.Expressive,
        // Contrast.High sube la distancia de tono HCT entre cada color y su "on": cumple WCAG AAA.
        contrastLevel = if (altoContraste) Contrast.High.value else Contrast.Default.value,
        // Standard en el uso diario (sin rebote, <300 ms); expressive solo donde se pide expresamente.
        motionScheme = MotionScheme.standard(),
        shapes = FORMAS,
        animate = true
    ) {
        val primary = MaterialTheme.colorScheme.primary
        val precio = remember(primary, oscuro) { coloresPrecio(primary, oscuro) }
        CompositionLocalProvider(
            LocalColoresPrecio provides precio,
            LocalTemaOscuro provides oscuro,
            LocalAltoContraste provides altoContraste,
            content = content
        )
    }
}

/**
 * Color de chip por provincia: matiz repartido con el angulo aureo (vecinas con colores bien
 * distintos), croma moderado y tonos M3 de contenedor (90/10 en claro, 30/90 en oscuro), asi que
 * el texto siempre cumple contraste. Armonizado ligeramente hacia el primario.
 */
@Composable
fun coloresProvincia(idProvincia: String): Pair<Color, Color> {
    val oscuro = LocalTemaOscuro.current
    val primary = MaterialTheme.colorScheme.primary
    return remember(idProvincia, oscuro, primary) {
        val hue = ((idProvincia.toIntOrNull() ?: 0) * 137.508) % 360.0
        fun tono(t: Double) = Hct.from(hue, 32.0, t).toColor().harmonize(primary)
        if (oscuro) tono(30.0) to tono(90.0) else tono(90.0) to tono(10.0)
    }
}

/**
 * Verde y rojo construidos en HCT con el mismo croma que el primario y armonizados hacia el,
 * para que no desentonen con la semilla. Tonos M3: 40/90 en claro, 80/30 en oscuro.
 */
private fun coloresPrecio(primary: Color, oscuro: Boolean): ColoresPrecio {
    val croma = primary.toHct().chroma.coerceIn(36.0, 60.0)
    fun tono(hue: Double, t: Double) = Hct.from(hue, croma, t).toColor().harmonize(primary)
    val verde = 145.0
    val rojo = 25.0
    val ambar = 70.0
    return if (oscuro) {
        ColoresPrecio(
            barato = tono(verde, 80.0), onBarato = tono(verde, 20.0),
            baratoContainer = tono(verde, 30.0), onBaratoContainer = tono(verde, 90.0),
            caro = tono(rojo, 80.0), onCaro = tono(rojo, 20.0),
            caroContainer = tono(rojo, 30.0), onCaroContainer = tono(rojo, 90.0),
            aviso = tono(ambar, 80.0), onAviso = tono(ambar, 20.0),
            avisoContainer = tono(ambar, 30.0), onAvisoContainer = tono(ambar, 90.0)
        )
    } else {
        ColoresPrecio(
            barato = tono(verde, 40.0), onBarato = tono(verde, 100.0),
            baratoContainer = tono(verde, 90.0), onBaratoContainer = tono(verde, 10.0),
            caro = tono(rojo, 40.0), onCaro = tono(rojo, 100.0),
            caroContainer = tono(rojo, 90.0), onCaroContainer = tono(rojo, 10.0),
            aviso = tono(ambar, 40.0), onAviso = tono(ambar, 100.0),
            avisoContainer = tono(ambar, 90.0), onAvisoContainer = tono(ambar, 10.0)
        )
    }
}
