package com.example.gasolineras.ui.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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

/**
 * Semilla azul petroleo: solo da el acento (primary y familia). Las superficies se fuerzan a
 * neutras (croma 4) para un aspecto sobrio; MaterialKolor genera en HCT el resto de paletas.
 */
private val SEMILLA = Color(0xFF1F5F8B)
internal val SEMILLA_HUE: Double = SEMILLA.toHct().hue

/** Croma de las superficies y sus textos: gris con un matiz apenas perceptible. */
private const val CROMA_NEUTRO = 4.0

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
        style = PaletteStyle.TonalSpot,
        // Contrast.High sube la distancia de tono HCT entre cada color y su "on": cumple WCAG AAA.
        contrastLevel = if (altoContraste) Contrast.High.value else Contrast.Default.value,
        // Standard en el uso diario (sin rebote, <300 ms); expressive solo donde se pide expresamente.
        motionScheme = MotionScheme.standard(),
        shapes = FORMAS,
        animate = true
    ) {
        // Superficies y textos neutros sobre el esquema generado. En alto contraste se usan los
        // mismos tonos de fondo: MaterialKolor ya separa mas el resto de roles "on".
        val base = MaterialTheme.colorScheme
        val esquema = remember(oscuro, base) {
            val s = superficiesNeutras(SEMILLA_HUE, oscuro)
            val (onSurface, onSurfaceVariant) = textoSobreSuperficie(SEMILLA_HUE, oscuro)
            base.copy(
                surface = s.getValue("surface"),
                surfaceContainerLowest = s.getValue("surfaceContainerLowest"),
                surfaceContainerLow = s.getValue("surfaceContainerLow"),
                surfaceContainer = s.getValue("surfaceContainer"),
                surfaceContainerHigh = s.getValue("surfaceContainerHigh"),
                surfaceContainerHighest = s.getValue("surfaceContainerHighest"),
                surfaceBright = s.getValue("surfaceBright"),
                surfaceDim = s.getValue("surfaceDim"),
                background = s.getValue("background"),
                surfaceVariant = s.getValue("surfaceVariant"),
                outlineVariant = outlineVariantNeutro(SEMILLA_HUE, oscuro),
                onSurface = onSurface,
                onBackground = onSurface,
                onSurfaceVariant = onSurfaceVariant
            )
        }
        // Se conservan motion, formas y tipografia del tema exterior (MotionScheme.standard()).
        MaterialTheme(
            colorScheme = esquema,
            motionScheme = MaterialTheme.motionScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography
        ) {
            // Precios a partir del primary del esquema final (el azul nuevo).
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
}

private fun neutro(hue: Double, tono: Double): Color = Hct.from(hue, CROMA_NEUTRO, tono).toColor()

/** Roles de superficie con sus tonos HCT (claro casi blanco, oscuro grafito). */
internal fun superficiesNeutras(hue: Double, oscuro: Boolean): Map<String, Color> {
    val tonos = if (oscuro) {
        listOf(
            "surface" to 6.0, "surfaceContainerLowest" to 4.0, "surfaceContainerLow" to 10.0,
            "surfaceContainer" to 12.0, "surfaceContainerHigh" to 17.0, "surfaceContainerHighest" to 22.0,
            "surfaceBright" to 24.0, "surfaceDim" to 6.0, "background" to 6.0, "surfaceVariant" to 30.0
        )
    } else {
        listOf(
            "surface" to 98.0, "surfaceContainerLowest" to 100.0, "surfaceContainerLow" to 96.0,
            "surfaceContainer" to 94.0, "surfaceContainerHigh" to 92.0, "surfaceContainerHighest" to 90.0,
            "surfaceBright" to 98.0, "surfaceDim" to 87.0, "background" to 98.0, "surfaceVariant" to 90.0
        )
    }
    return tonos.associate { (rol, t) -> rol to neutro(hue, t) }
}

/** Trazo de separadores y bordes finos: T86 en claro, T30 en oscuro. */
internal fun outlineVariantNeutro(hue: Double, oscuro: Boolean): Color =
    neutro(hue, if (oscuro) 30.0 else 86.0)

/** onSurface (T10/T90) y onSurfaceVariant (T30/T80), ambos neutros. */
internal fun textoSobreSuperficie(hue: Double, oscuro: Boolean): Pair<Color, Color> =
    if (oscuro) neutro(hue, 90.0) to neutro(hue, 80.0) else neutro(hue, 10.0) to neutro(hue, 30.0)

/** Razon de contraste WCAG 2.x entre dos colores (1..21). */
internal fun contraste(a: Color, b: Color): Double {
    val la = a.luminance().toDouble()
    val lb = b.luminance().toDouble()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** Colores de precio sin Compose: primario sintetico con el tono M3 de primary (40 / 80). */
internal fun coloresPrecioPara(hue: Double, oscuro: Boolean): ColoresPrecio =
    coloresPrecio(Hct.from(hue, 48.0, if (oscuro) 80.0 else 40.0).toColor(), oscuro)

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
 * Verde y rojo construidos en HCT y armonizados hacia el primario, con croma acotado a 24-36
 * para que se lean sobrios junto a las superficies neutras. Tonos M3: 40/90 en claro, 80/30 en oscuro.
 */
private fun coloresPrecio(primary: Color, oscuro: Boolean): ColoresPrecio {
    val croma = primary.toHct().chroma.coerceIn(24.0, 36.0)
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
