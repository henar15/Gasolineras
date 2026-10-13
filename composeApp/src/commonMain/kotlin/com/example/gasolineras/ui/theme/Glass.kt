package com.example.gasolineras.ui.theme

import androidx.compose.foundation.background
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
    // Alto contraste: superficie opaca. La transparencia deja pasar texto de la lista por detras y
    // baja el contraste efectivo de lo que hay encima (equivale a "reducir transparencia" de iOS).
    val fondo = if (LocalAltoContraste.current) {
        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
    } else {
        Modifier.hazeBlur(
            input = HazeInput.Sources(state),
            style = HazeMaterials.thin(MaterialTheme.colorScheme.surfaceContainer)
        )
    }
    val borde = if (LocalAltoContraste.current) {
        MaterialTheme.colorScheme.outline
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .then(fondo)
            .border(1.dp, borde, shape),
        content = content
    )
}
