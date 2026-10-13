package com.example.gasolineras.ui.theme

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
    val onCaroContainer: Color
)

val LocalColoresPrecio = staticCompositionLocalOf<ColoresPrecio> { error("Sin TemaGasolineras") }

@Composable
fun TemaGasolineras(content: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    DynamicMaterialExpressiveTheme(
        seedColor = SEMILLA,
        isDark = oscuro,
        style = PaletteStyle.Expressive,
        motionScheme = MotionScheme.expressive(),
        shapes = FORMAS,
        animate = true
    ) {
        val primary = MaterialTheme.colorScheme.primary
        val precio = remember(primary, oscuro) { coloresPrecio(primary, oscuro) }
        CompositionLocalProvider(LocalColoresPrecio provides precio, content = content)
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
    return if (oscuro) {
        ColoresPrecio(
            barato = tono(verde, 80.0), onBarato = tono(verde, 20.0),
            baratoContainer = tono(verde, 30.0), onBaratoContainer = tono(verde, 90.0),
            caro = tono(rojo, 80.0), onCaro = tono(rojo, 20.0),
            caroContainer = tono(rojo, 30.0), onCaroContainer = tono(rojo, 90.0)
        )
    } else {
        ColoresPrecio(
            barato = tono(verde, 40.0), onBarato = tono(verde, 100.0),
            baratoContainer = tono(verde, 90.0), onBaratoContainer = tono(verde, 10.0),
            caro = tono(rojo, 40.0), onCaro = tono(rojo, 100.0),
            caroContainer = tono(rojo, 90.0), onCaroContainer = tono(rojo, 10.0)
        )
    }
}
