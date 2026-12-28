package com.example.gasolineras.core.ui.components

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
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.gasolineras.core.domain.FuelFamily
import com.example.gasolineras.core.platform.rememberReduceMotion
import com.example.gasolineras.core.theme.ExpressiveMotion
import com.example.gasolineras.core.theme.LocalDarkTheme
import com.example.gasolineras.core.theme.LocalHighContrast
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.glassAlpha
import kotlinx.coroutines.launch

/**
 * Single-choice chip (fuel, distance). Unchecked it is a pill; when checked it changes shape to a rounded square with
 * an accent fill and a check on the left.
 *
 * [overMap]: over the map the unchecked background is glass with a shadow; outside the map glass adds nothing and it
 * is opaque surfaceContainerHigh, with no shadow.
 *
 * It does not use the M3 ToggleButton: its morph takes the theme motionScheme (standard, no bounce), the color jumps
 * without animating and it forces Role.Checkbox ("checked box" in TalkBack). Everything uses animate*AsState
 * (interruptible) and depends only on [selected]: with "Remove animations" it jumps straight to the final state
 * (fill, check and shape). Haptics are supplied by the caller (only when something really changes).
 *
 * [family]: a fuel chip shows its family's label shape before the name (D7-A); other chips (distance, vehicle type)
 * leave it null.
 */
@Composable
internal fun FuelChip(
    text: String,
    selectedItem: Boolean,
    onClick: () -> Unit,
    role: Role = Role.RadioButton,
    overMap: Boolean = true,
    /** false in rows that do not scroll (FlowRow): otherwise bringIntoView would move the screen scroll. */
    followWhenMarked: Boolean = true,
    family: FuelFamily? = null
) {
    val expressive = ExpressiveMotion
    val reduceMotion = rememberReduceMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val spatialSpec = if (reduceMotion) snap() else expressive.fastSpatialSpec<Float>()

    // Shape: expressive spatial spring (slight bounce). Interpolated in dp and not in %, because above 50 % the
    // radius is clipped and the bounce would not show.
    val progress by animateFloatAsState(targetValue = if (selectedItem) 1f else 0f, animationSpec = spatialSpec)
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) CHIP_PRESS_SCALE else 1f,
        animationSpec = spatialSpec
    )
    val shape = RoundedCornerShape(lerp(ChipHeight / 2, 10.dp, progress).coerceAtLeast(0.dp))
    val (background, content, border) = rememberChipColors(selectedItem, overMap)

    // The chosen one always in view: when checked it grows (check) and the row may have it half out. It is also
    // followed while it grows, so the check is not cut off.
    val toView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Row(
        modifier = Modifier
            .bringIntoViewRequester(toView)
            .onSizeChanged { if (selectedItem && followWhenMarked) scope.launch { toView.bringIntoView() } }
            .minimumInteractiveComponentSize()
            .heightIn(min = ChipHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(if (overMap) Modifier.shadow(2.dp, shape) else Modifier)
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .selectable(
                selected = selectedItem,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = role,
                onClick = onClick
            )
            .padding(horizontal = Spacing.card),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            // Fixed chip height: the check only changes the width, never the row height.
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
            if (family != null) FuelFamilyShape(family, FamilyShapeSize, Modifier.padding(end = Spacing.item))
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun rememberChipColors(selectedItem: Boolean, overMap: Boolean): Triple<Color, Color, Color> {
    val expressive = ExpressiveMotion
    val scheme = MaterialTheme.colorScheme
    val highContrast = LocalHighContrast.current
    val restBackground = if (overMap) {
        scheme.surfaceContainerLowest.copy(alpha = glassAlpha(LocalDarkTheme.current, highContrast))
    } else {
        scheme.surfaceContainerHigh
    }
    val restBorder = if (highContrast) scheme.outline else scheme.outlineVariant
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
    return Triple(background, content, border)
}

private val ChipHeight = 36.dp
private val FamilyShapeSize = 16.dp
private const val CHIP_PRESS_SCALE = 0.96f
