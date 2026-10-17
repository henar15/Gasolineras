package com.example.gasolineras.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.gasolineras.ui.theme.LocalAltoContraste
import com.example.gasolineras.ui.theme.LocalTemaOscuro
import com.example.gasolineras.ui.theme.alfaVidrio
import kotlinx.coroutines.launch

/**
 * Chip de opción única (combustible, distancia). Sin marcar es una píldora; al marcarse cambia de
 * forma a cuadrado redondeado con relleno de acento y un check a la izquierda.
 *
 * [sobreMapa]: sobre el mapa el fondo sin marcar es vidrio con sombra; fuera del mapa el vidrio no
 * aporta y es surfaceContainerHigh opaco, sin sombra.
 *
 * No usa ToggleButton de M3: su morph toma el motionScheme del tema (standard, sin rebote), el
 * color salta sin animar y fuerza Role.Checkbox ("casilla marcada" en TalkBack).
 * Todo va con animate*AsState (interrumpible) y depende solo de [seleccionado]: con
 * "Quitar animaciones" salta directamente al estado final (relleno, check y forma).
 * La háptica la pone el llamador (solo cuando de verdad cambia algo).
 */
@Composable
internal fun ChipCombustible(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
    rol: Role = Role.RadioButton,
    sobreMapa: Boolean = true,
    /** false en filas que no se desplazan (FlowRow): si no, el bringIntoView movería el scroll de la pantalla. */
    seguirAlMarcarse: Boolean = true
) {
    val expressive = remember { MotionScheme.expressive() }
    val esquema = MaterialTheme.colorScheme
    val alto = LocalAltoContraste.current

    // Forma: spring espacial expressive (rebote leve). Se interpola en dp y no en %, porque por
    // encima del 50 % el radio se recorta y el rebote no se vería.
    val progreso by animateFloatAsState(
        targetValue = if (seleccionado) 1f else 0f,
        animationSpec = expressive.fastSpatialSpec()
    )
    val forma = RoundedCornerShape(lerp(AltoChip / 2, 10.dp, progreso).coerceAtLeast(0.dp))

    // Color: effects, sin rebote.
    val fondoReposo = if (sobreMapa) {
        esquema.surfaceContainerLowest.copy(alpha = alfaVidrio(LocalTemaOscuro.current, alto))
    } else {
        esquema.surfaceContainerHigh
    }
    val bordeReposo = if (alto) esquema.outline else esquema.outlineVariant
    val fondo by animateColorAsState(
        if (seleccionado) esquema.primaryContainer else fondoReposo,
        expressive.fastEffectsSpec()
    )
    val contenido by animateColorAsState(
        if (seleccionado) esquema.onPrimaryContainer else esquema.onSurface,
        expressive.fastEffectsSpec()
    )
    val borde by animateColorAsState(
        if (seleccionado) bordeReposo.copy(alpha = 0f) else bordeReposo,
        expressive.fastEffectsSpec()
    )

    // El elegido siempre a la vista: al marcarse crece (check) y la fila puede tenerlo medio fuera.
    // Se sigue también mientras crece, para que el check no quede cortado.
    val aLaVista = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Row(
        modifier = Modifier
            .bringIntoViewRequester(aLaVista)
            .onSizeChanged { if (seleccionado && seguirAlMarcarse) scope.launch { aLaVista.bringIntoView() } }
            .minimumInteractiveComponentSize()
            .height(AltoChip)
            .then(if (sobreMapa) Modifier.shadow(2.dp, forma) else Modifier)
            .clip(forma)
            .background(fondo)
            .border(1.dp, borde, forma)
            .selectable(selected = seleccionado, role = rol, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contenido) {
            // Alto fijo del chip: el check solo cambia el ancho, nunca la altura de la fila.
            AnimatedVisibility(
                visible = seleccionado,
                enter = fadeIn(expressive.fastEffectsSpec()) +
                    expandHorizontally(expressive.fastSpatialSpec(), expandFrom = Alignment.Start),
                exit = fadeOut(expressive.fastEffectsSpec()) +
                    shrinkHorizontally(expressive.fastSpatialSpec(), shrinkTowards = Alignment.Start)
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp).size(18.dp)
                )
            }
            Text(texto, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

private val AltoChip = 36.dp
