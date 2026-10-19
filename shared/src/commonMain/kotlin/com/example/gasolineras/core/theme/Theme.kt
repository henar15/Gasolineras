package com.example.gasolineras.core.theme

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
import com.example.gasolineras.core.platform.ApplySystemBars
import com.example.gasolineras.core.settings.ThemeMode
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
private val SEED = Color(0xFF1F5F8B)
internal val SEED_HUE: Double = SEED.toHct().hue

/** Croma de las superficies y sus textos: gris con un matiz apenas perceptible. */
private const val NEUTRAL_CHROMA = 4.0

/** Esquinas mas generosas que el M3 base: el caracter "Expressive". */
private val SHAPES = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/** Colores semanticos de precio (barato / caro), con sus contenedores. */
@Immutable
data class PriceColors(
    val cheap: Color,
    val onCheap: Color,
    val cheapContainer: Color,
    val onCheapContainer: Color,
    val expensive: Color,
    val onExpensive: Color,
    val expensiveContainer: Color,
    val onExpensiveContainer: Color,
    val notice: Color,
    val onNotice: Color,
    val noticeContainer: Color,
    val onNoticeContainer: Color
)

val LocalPriceColors = staticCompositionLocalOf<PriceColors> { error("Sin TemaGasolineras") }

/** Tema efectivo de la app (puede no coincidir con el del sistema si el usuario lo fuerza). */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** Alto contraste: superficies opacas en vez de cristal (ver SuperficieGlass). */
val LocalHighContrast = staticCompositionLocalOf { false }

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GasolinerasTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    ApplySystemBars(dark)
    DynamicMaterialExpressiveTheme(
        seedColor = SEED,
        isDark = dark,
        style = PaletteStyle.TonalSpot,
        // Contrast.High sube la distancia de tono HCT entre cada color y su "on": cumple WCAG AAA.
        contrastLevel = if (highContrast) Contrast.High.value else Contrast.Default.value,
        // Standard en el uso diario (sin rebote, <300 ms); expressive solo donde se pide expresamente.
        motionScheme = MotionScheme.standard(),
        shapes = SHAPES,
        animate = true
    ) {
        // Superficies y textos neutros sobre el esquema generado. En alto contraste se usan los
        // mismos tonos de fondo: MaterialKolor ya separa mas el resto de roles "on".
        val base = MaterialTheme.colorScheme
        val scheme = remember(dark, base) {
            val s = neutralSurfaces(SEED_HUE, dark)
            val (onSurface, onSurfaceVariant) = textOnSurface(SEED_HUE, dark)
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
                outlineVariant = neutralOutlineVariant(SEED_HUE, dark),
                onSurface = onSurface,
                onBackground = onSurface,
                onSurfaceVariant = onSurfaceVariant
            )
        }
        // Se conservan motion, formas y tipografia del tema exterior (MotionScheme.standard()).
        MaterialTheme(
            colorScheme = scheme,
            motionScheme = MaterialTheme.motionScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography
        ) {
            // Precios a partir del primary del esquema final (el azul nuevo).
            val primary = MaterialTheme.colorScheme.primary
            val price = remember(primary, dark) { priceColors(primary, dark) }
            CompositionLocalProvider(
                LocalPriceColors provides price,
                LocalDarkTheme provides dark,
                LocalHighContrast provides highContrast,
                content = content
            )
        }
    }
}

private fun neutral(hue: Double, toneValue: Double): Color = Hct.from(hue, NEUTRAL_CHROMA, toneValue).toColor()

/** Roles de superficie con sus tonos HCT (claro casi blanco, oscuro grafito). */
internal fun neutralSurfaces(hue: Double, dark: Boolean): Map<String, Color> {
    val tones = if (dark) {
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
    return tones.associate { (role, t) -> role to neutral(hue, t) }
}

/** Trazo de separadores y bordes finos: T86 en claro, T30 en oscuro. */
internal fun neutralOutlineVariant(hue: Double, dark: Boolean): Color =
    neutral(hue, if (dark) 30.0 else 86.0)

/** onSurface (T10/T90) y onSurfaceVariant (T30/T80), ambos neutros. */
internal fun textOnSurface(hue: Double, dark: Boolean): Pair<Color, Color> =
    if (dark) neutral(hue, 90.0) to neutral(hue, 80.0) else neutral(hue, 10.0) to neutral(hue, 30.0)

/** Razon de contraste WCAG 2.x entre dos colores (1..21). */
internal fun contrast(a: Color, b: Color): Double {
    val la = a.luminance().toDouble()
    val lb = b.luminance().toDouble()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** Colores de precio sin Compose: primario sintetico con el tono M3 de primary (40 / 80). */
internal fun priceColorsFor(hue: Double, dark: Boolean): PriceColors =
    priceColors(Hct.from(hue, 48.0, if (dark) 80.0 else 40.0).toColor(), dark)

/**
 * Color de chip por provincia: matiz repartido con el angulo aureo (vecinas con colores bien
 * distintos), croma moderado y tonos M3 de contenedor (90/10 en claro, 30/90 en oscuro), asi que
 * el texto siempre cumple contraste. Armonizado ligeramente hacia el primario.
 */
@Composable
fun provinceColors(provinceId: String): Pair<Color, Color> {
    val dark = LocalDarkTheme.current
    val primary = MaterialTheme.colorScheme.primary
    return remember(provinceId, dark, primary) {
        val hue = ((provinceId.toIntOrNull() ?: 0) * 137.508) % 360.0
        fun toneValue(t: Double) = Hct.from(hue, 32.0, t).toColor().harmonize(primary)
        if (dark) toneValue(30.0) to toneValue(90.0) else toneValue(90.0) to toneValue(10.0)
    }
}

/**
 * Verde y rojo construidos en HCT y armonizados hacia el primario, con croma acotado a 24-36
 * para que se lean sobrios junto a las superficies neutras. Tonos M3: 40/90 en claro, 80/30 en oscuro.
 */
private fun priceColors(primary: Color, dark: Boolean): PriceColors {
    val chroma = primary.toHct().chroma.coerceIn(24.0, 36.0)
    fun toneValue(hue: Double, t: Double) = Hct.from(hue, chroma, t).toColor().harmonize(primary)
    val greenColor = 145.0
    val redColor = 25.0
    val amber = 70.0
    return if (dark) {
        PriceColors(
            cheap = toneValue(greenColor, 80.0), onCheap = toneValue(greenColor, 20.0),
            cheapContainer = toneValue(greenColor, 30.0), onCheapContainer = toneValue(greenColor, 90.0),
            expensive = toneValue(redColor, 80.0), onExpensive = toneValue(redColor, 20.0),
            expensiveContainer = toneValue(redColor, 30.0), onExpensiveContainer = toneValue(redColor, 90.0),
            notice = toneValue(amber, 80.0), onNotice = toneValue(amber, 20.0),
            noticeContainer = toneValue(amber, 30.0), onNoticeContainer = toneValue(amber, 90.0)
        )
    } else {
        PriceColors(
            cheap = toneValue(greenColor, 40.0), onCheap = toneValue(greenColor, 100.0),
            cheapContainer = toneValue(greenColor, 90.0), onCheapContainer = toneValue(greenColor, 10.0),
            expensive = toneValue(redColor, 40.0), onExpensive = toneValue(redColor, 100.0),
            expensiveContainer = toneValue(redColor, 90.0), onExpensiveContainer = toneValue(redColor, 10.0),
            notice = toneValue(amber, 40.0), onNotice = toneValue(amber, 100.0),
            noticeContainer = toneValue(amber, 90.0), onNoticeContainer = toneValue(amber, 10.0)
        )
    }
}
