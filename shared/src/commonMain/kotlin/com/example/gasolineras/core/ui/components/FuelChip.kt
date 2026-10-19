package com.example.gasolineras.core.ui.components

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
import com.example.gasolineras.core.theme.LocalDarkTheme
import com.example.gasolineras.core.theme.LocalHighContrast
import com.example.gasolineras.core.theme.glassAlpha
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
internal fun FuelChip(
    text: String,
    selectedItem: Boolean,
    onClick: () -> Unit,
    role: Role = Role.RadioButton,
    overMap: Boolean = true,
    /** false en filas que no se desplazan (FlowRow): si no, el bringIntoView movería el scroll de la pantalla. */
    followWhenMarked: Boolean = true
) {
    val expressive = remember { MotionScheme.expressive() }
    val scheme = MaterialTheme.colorScheme
    val height = LocalHighContrast.current

    // Forma: spring espacial expressive (rebote leve). Se interpola en dp y no en %, porque por
    // encima del 50 % el radio se recorta y el rebote no se vería.
    val progress by animateFloatAsState(
        targetValue = if (selectedItem) 1f else 0f,
        animationSpec = expressive.fastSpatialSpec()
    )
    val shape = RoundedCornerShape(lerp(ChipHeight / 2, 10.dp, progress).coerceAtLeast(0.dp))

    // Color: effects, sin rebote.
    val restBackground = if (overMap) {
        scheme.surfaceContainerLowest.copy(alpha = glassAlpha(LocalDarkTheme.current, height))
    } else {
        scheme.surfaceContainerHigh
    }
    val restBorder = if (height) scheme.outline else scheme.outlineVariant
    val background by animateColorAsState(
        if (selectedItem) scheme.primaryContainer else restBackground,
        expressive.fastEffectsSpec()
    )
    val content by animateColorAsState(
        if (selectedItem) scheme.onPrimaryContainer else scheme.onSurface,
        expressive.fastEffectsSpec()
    )
    val border by animateColorAsState(
        if (selectedItem) restBorder.copy(alpha = 0f) else restBorder,
        expressive.fastEffectsSpec()
    )

    // El elegido siempre a la vista: al marcarse crece (check) y la fila puede tenerlo medio fuera.
    // Se sigue también mientras crece, para que el check no quede cortado.
    val toView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Row(
        modifier = Modifier
            .bringIntoViewRequester(toView)
            .onSizeChanged { if (selectedItem && followWhenMarked) scope.launch { toView.bringIntoView() } }
            .minimumInteractiveComponentSize()
            .height(ChipHeight)
            .then(if (overMap) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .selectable(selected = selectedItem, role = role, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            // Alto fijo del chip: el check solo cambia el ancho, nunca la altura de la fila.
            AnimatedVisibility(
                visible = selectedItem,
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
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

private val ChipHeight = 36.dp
