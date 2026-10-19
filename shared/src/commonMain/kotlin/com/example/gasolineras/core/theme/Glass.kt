package com.example.gasolineras.core.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials

/**
 * "Glass" surface: blurs what passes behind (content marked with hazeSource on the same [state]), with a
 * surface-color tint and a light edge. Only for floating chrome; prices go on opaque surfaces for legibility.
 */
@Composable
fun GlassSurface(
    state: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable BoxScope.() -> Unit
) {
    // High contrast: opaque surface. Transparency lets list text show through from behind and lowers the effective
    // contrast of what is on top (equivalent to iOS "reduce transparency").
    val background = if (LocalHighContrast.current) {
        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
    } else {
        Modifier.hazeBlur(
            input = HazeInput.Sources(state),
            style = HazeMaterials.thin(MaterialTheme.colorScheme.surfaceContainer)
        )
    }
    val border = if (LocalHighContrast.current) {
        MaterialTheme.colorScheme.outline
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .then(background)
            .border(1.dp, border, shape),
        content = content
    )
}

/**
 * Opacity of the floating glass. Shared with ThemeTest, which checks that the text keeps >= 4.5:1 over the worst
 * possible map background. With high contrast, opaque.
 */
internal fun glassAlpha(dark: Boolean, highContrast: Boolean): Float =
    if (highContrast) 1f else if (dark) 0.78f else 0.86f

/**
 * "Glass" for the chrome that floats over the native map (which cannot be blurred): translucent surface, light edge
 * and soft shadow. With high contrast, opaque and with a border.
 */
/** Large panels with lots of text (suggestions): almost opaque, the map is only hinted at. */
internal const val GLASS_PANEL_ALPHA = 0.96f

@Composable
fun Modifier.floatingGlass(shape: Shape, elevationAmount: Dp = 6.dp, opaque: Boolean = false): Modifier =
    floatingGlass(shape, elevationAmount, opaqueProgress = if (opaque) 1f else 0f)

/**
 * Same as the one above, with adjustable opacity: [opaqueProgress] goes from 0 (normal glass) to 1 (panel). Used to
 * animate the change with an effects spec in a container that transforms.
 */
@Composable
fun Modifier.floatingGlass(shape: Shape, elevationAmount: Dp = 6.dp, opaqueProgress: Float): Modifier {
    val height = LocalHighContrast.current
    val dark = LocalDarkTheme.current
    val base = glassAlpha(dark, height)
    val panel = maxOf(GLASS_PANEL_ALPHA, base)
    val background = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = base + (panel - base) * opaqueProgress.coerceIn(0f, 1f))
    val edge = if (height) MaterialTheme.colorScheme.outline else Color.White.copy(alpha = if (dark) 0.10f else 0.65f)
    return this
        .shadow(elevationAmount, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
        .clip(shape)
        .background(background)
        .border(1.dp, edge, shape)
}
