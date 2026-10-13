package com.example.gasolineras.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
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
fun SuperficieGlass(
    state: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(state),
                style = HazeMaterials.thin(MaterialTheme.colorScheme.surfaceContainer)
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape),
        content = content
    )
}
