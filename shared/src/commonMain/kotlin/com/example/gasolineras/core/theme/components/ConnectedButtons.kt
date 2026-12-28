package com.example.gasolineras.core.theme.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import com.example.gasolineras.core.platform.rememberReduceMotion
import com.example.gasolineras.core.theme.ExpressiveMotion
import com.example.gasolineras.core.theme.Spacing

/**
 * Single-choice connected button group (M3 Expressive "connected button group").
 *
 * A full-width row with buttons of equal weight. The outer ends are pills; the inner joints, small corners that fully
 * round in the selected one (morph with an expressive spring in dp, like [FuelChip]). The selected one has an accent
 * fill and a check.
 *
 * Everything uses animate*AsState and depends only on state: it is interruptible and with "Remove animations" it
 * jumps to the final state. Haptics are supplied by the caller.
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
    val expressive = ExpressiveMotion
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = rememberReduceMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    // Shape: expressive spatial, interpolated in dp (in % the radius would be clipped and the bounce would not show).
    val progress by animateFloatAsState(
        targetValue = if (selectedItem) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else expressive.fastSpatialSpec()
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabledFlag && !reduceMotion) PRESS_SCALE else 1f,
        animationSpec = if (reduceMotion) snap() else expressive.fastSpatialSpec()
    )
    val inner = lerp(INNER_RADIUS, OUTER_RADIUS, progress).coerceAtLeast(0.dp)
    val start = if (firstItem) OUTER_RADIUS else inner
    val end = if (last) OUTER_RADIUS else inner
    val shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)

    // Color and alpha: effects, no bounce.
    val background by animateColorAsState(
        if (selectedItem) scheme.primaryContainer else scheme.surfaceContainerHigh,
        expressive.fastEffectsSpec()
    )
    val content by animateColorAsState(
        if (selectedItem) scheme.onPrimaryContainer else scheme.onSurface,
        expressive.fastEffectsSpec()
    )
    val buttonAlpha by animateFloatAsState(if (enabledFlag) 1f else DISABLED_ALPHA, expressive.fastEffectsSpec())

    // Like FuelChip: 48 dp touch area, 40 visible button; the ripple follows the shape.
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(HEIGHT)
            .graphicsLayer {
                alpha = buttonAlpha
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(background)
            .selectable(
                selected = selectedItem,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabledFlag,
                role = Role.RadioButton,
                onClick = onClick
            )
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
                    modifier = Modifier.padding(end = Spacing.item).size(18.dp)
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
private const val PRESS_SCALE = 0.96f
