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
import com.example.gasolineras.core.domain.ThemeMode
import com.materialkolor.Contrast
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.harmonize
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct

/**
 * The named hues of the palette (HCT degrees). Nothing in the code is a fixed hex: moving the palette is changing these
 * numbers. The pure functions of this file take them as a parameter so tests can try any set.
 */
internal data class ThemeHues(
    /** The accent (lilac): the seed of MaterialKolor, so primary and its containers come from it. */
    val action: Double,
    /** The warm tint of the surfaces and their texts. */
    val cream: Double,
    val gasoline: Double,
    val diesel: Double,
    val gas: Double
)

/** Provisional set read from the Mix prototypes (peach, sky, mint); P2 of R8 confirms or moves it. */
internal val DEFAULT_HUES = ThemeHues(action = 300.0, cream = 95.0, gasoline = 57.0, diesel = 233.0, gas = 168.0)

/** Chroma and tone of the seed: it only provides the accent hue; MaterialKolor generates the rest in HCT. */
private const val SEED_CHROMA = 48.0
private const val SEED_TONE = 40.0

internal fun seedColor(hues: ThemeHues): Color = Hct.from(hues.action, SEED_CHROMA, SEED_TONE).toColor()

/** Chroma of the texts and borders: gray with a barely perceptible hue. */
private const val NEUTRAL_CHROMA = 4.0

/** Chroma of the surfaces: the cream is faint (the prototypes' base is about 3.5 at tone 95). */
private const val CREAM_CHROMA = 5.0

/** More generous corners than base M3: the "Expressive" character. */
private val SHAPES = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/** Semantic price colors (cheap / expensive), with their containers. */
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

/** Effective app theme (may differ from the system one if the user forces it). */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** High contrast: opaque surfaces instead of glass (see GlassSurface). */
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
        seedColor = seedColor(DEFAULT_HUES),
        isDark = dark,
        style = PaletteStyle.TonalSpot,
        // Contrast.High raises the HCT tone distance between each color and its "on": meets WCAG AAA.
        contrastLevel = if (highContrast) Contrast.High.value else Contrast.Default.value,
        // Standard in daily use (no bounce, <300 ms); expressive only where explicitly requested.
        motionScheme = MotionScheme.standard(),
        shapes = SHAPES,
        animate = true
    ) {
        // Neutral surfaces and texts over the generated scheme. In high contrast the same background tones are used:
        // MaterialKolor already separates the rest of the "on" roles further.
        val base = MaterialTheme.colorScheme
        val scheme = remember(dark, base) {
            val s = neutralSurfaces(DEFAULT_HUES.cream, dark)
            val (onSurface, onSurfaceVariant) = textOnSurface(DEFAULT_HUES.cream, dark)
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
                outlineVariant = neutralOutlineVariant(DEFAULT_HUES.cream, dark),
                onSurface = onSurface,
                onBackground = onSurface,
                onSurfaceVariant = onSurfaceVariant
            )
        }
        // The motion, shapes and typography of the outer theme are kept (MotionScheme.standard()).
        MaterialTheme(
            colorScheme = scheme,
            motionScheme = MaterialTheme.motionScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography
        ) {
            // Prices from the primary of the final scheme (the new blue).
            val primary = MaterialTheme.colorScheme.primary
            val price = remember(primary, dark) { priceColors(primary, dark) }
            val families = remember(dark, highContrast) { fuelFamilyColorsFor(DEFAULT_HUES, dark, highContrast) }
            val typography = MaterialTheme.typography
            val priceType = remember(typography) { priceTypography(typography) }
            CompositionLocalProvider(
                LocalPriceColors provides price,
                LocalFuelFamilyColors provides families,
                LocalPriceTypography provides priceType,
                LocalDarkTheme provides dark,
                LocalHighContrast provides highContrast,
                content = content
            )
        }
    }
}

private fun neutral(hue: Double, toneValue: Double, chroma: Double = NEUTRAL_CHROMA): Color =
    Hct.from(hue, chroma, toneValue).toColor()

/** Surface roles with their HCT tones (light cream, dark warm graphite). */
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
    return tones.associate { (role, t) -> role to neutral(hue, t, CREAM_CHROMA) }
}

/** Stroke of dividers and thin borders: T86 in light, T30 in dark. */
internal fun neutralOutlineVariant(hue: Double, dark: Boolean): Color =
    neutral(hue, if (dark) 30.0 else 86.0)

/** onSurface (T10/T90) and onSurfaceVariant (T30/T80), both neutral. */
internal fun textOnSurface(hue: Double, dark: Boolean): Pair<Color, Color> =
    if (dark) neutral(hue, 90.0) to neutral(hue, 80.0) else neutral(hue, 10.0) to neutral(hue, 30.0)

/** WCAG 2.x contrast ratio between two colors (1..21). */
internal fun contrast(a: Color, b: Color): Double {
    val la = a.luminance().toDouble()
    val lb = b.luminance().toDouble()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** Price colors without Compose: synthetic primary with the M3 tone of primary (40 / 80). */
internal fun priceColorsFor(hue: Double, dark: Boolean): PriceColors =
    priceColors(Hct.from(hue, 48.0, if (dark) 80.0 else 40.0).toColor(), dark)

/**
 * Chip color per province: hue spread with the golden angle (neighbors with very different colors), moderate chroma
 * and M3 container tones (90/10 in light, 30/90 in dark), so the text always meets contrast. Slightly harmonized
 * towards the primary.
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
 * Green and red built in HCT and harmonized towards the primary, with chroma bounded to 24-36 so they read sober next
 * to the neutral surfaces. M3 tones: 40/90 in light, 80/30 in dark.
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
