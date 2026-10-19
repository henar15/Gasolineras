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
 * Superficie "cristal": desenfoca lo que pasa por detras (contenido marcado con hazeSource
 * sobre el mismo [state]), con tinte del color de superficie y un filo claro.
 * Solo para cromeria flotante; los precios van sobre superficies opacas por legibilidad.
 */
@Composable
fun GlassSurface(
    state: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable BoxScope.() -> Unit
) {
    // Alto contraste: superficie opaca. La transparencia deja pasar texto de la lista por detras y
    // baja el contraste efectivo de lo que hay encima (equivale a "reducir transparencia" de iOS).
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
 * Opacidad del vidrio flotante. Compartida con TemaTest, que comprueba que el texto mantiene
 * >= 4,5:1 sobre el peor fondo de mapa posible. Con alto contraste, opaco.
 */
internal fun glassAlpha(dark: Boolean, highContrast: Boolean): Float =
    if (highContrast) 1f else if (dark) 0.78f else 0.86f

/**
 * "Vidrio" para la cromeria que flota sobre el mapa nativo (que no se puede desenfocar):
 * superficie translucida, filo claro y sombra suave. Con alto contraste, opaco y con borde.
 */
/** Paneles grandes con mucho texto (sugerencias): casi opacos, el mapa solo se intuye. */
internal const val GLASS_PANEL_ALPHA = 0.96f

@Composable
fun Modifier.floatingGlass(shape: Shape, elevationAmount: Dp = 6.dp, opaque: Boolean = false): Modifier =
    floatingGlass(shape, elevationAmount, opaqueProgress = if (opaque) 1f else 0f)

/**
 * Igual que la de arriba, con la opacidad graduable: [progresoOpaco] va de 0 (vidrio normal) a 1
 * (panel). Sirve para animar el paso con un spec de effects en un contenedor que se transforma.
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
