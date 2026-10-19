package com.example.gasolineras.core.theme.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

/**
 * Grupo de botones conectados de opción única (M3 Expressive "connected button group").
 *
 * Una fila a todo el ancho con botones de igual peso. Los extremos exteriores son píldora; las
 * uniones interiores, esquinas pequeñas que en el seleccionado se redondean del todo (morph con
 * spring expressive en dp, como [ChipCombustible]). El seleccionado lleva relleno de acento y check.
 *
 * Todo va con animate*AsState y depende solo del estado: es interrumpible y con "Quitar
 * animaciones" salta al estado final. La háptica la pone el llamador.
 */
@Composable
internal fun <T> ConnectedButtons(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelection: (T) -> Unit,
    enabled: (T) -> Boolean = { true },
    disabledDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(SEPARATION),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { i, option ->
            ConnectedButton(
                text = label(option),
                selectedItem = option == selected,
                enabledFlag = enabled(option),
                firstItem = i == 0,
                last = i == options.lastIndex,
                disabledDescription = disabledDescription,
                onClick = { onSelection(option) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ConnectedButton(
    text: String,
    selectedItem: Boolean,
    enabledFlag: Boolean,
    firstItem: Boolean,
    last: Boolean,
    disabledDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val expressive = remember { MotionScheme.expressive() }
    val scheme = MaterialTheme.colorScheme

    // Forma: spatial expressive, interpolado en dp (en % el radio se recortaría y no se vería el rebote).
    val progress by animateFloatAsState(
        targetValue = if (selectedItem) 1f else 0f,
        animationSpec = expressive.fastSpatialSpec()
    )
    val inner = lerp(INNER_RADIUS, OUTER_RADIUS, progress).coerceAtLeast(0.dp)
    val start = if (firstItem) OUTER_RADIUS else inner
    val end = if (last) OUTER_RADIUS else inner
    val shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)

    // Color y alfa: effects, sin rebote.
    val background by animateColorAsState(
        if (selectedItem) scheme.primaryContainer else scheme.surfaceContainerHigh,
        expressive.fastEffectsSpec()
    )
    val content by animateColorAsState(
        if (selectedItem) scheme.onPrimaryContainer else scheme.onSurface,
        expressive.fastEffectsSpec()
    )
    val buttonAlpha by animateFloatAsState(if (enabledFlag) 1f else DISABLED_ALPHA, expressive.fastEffectsSpec())

    // Como ChipCombustible: área táctil de 48 dp, botón visible de 40; el ripple sigue la forma.
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(HEIGHT)
            .graphicsLayer { alpha = buttonAlpha }
            .clip(shape)
            .background(background)
            .selectable(selected = selectedItem, enabled = enabledFlag, role = Role.RadioButton, onClick = onClick)
            .then(
                if (!enabledFlag && disabledDescription != null) {
                    Modifier.semantics { stateDescription = disabledDescription }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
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
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val HEIGHT = 40.dp
private val SEPARATION = 2.dp
private val OUTER_RADIUS = 20.dp
private val INNER_RADIUS = 6.dp
private const val DISABLED_ALPHA = 0.38f
