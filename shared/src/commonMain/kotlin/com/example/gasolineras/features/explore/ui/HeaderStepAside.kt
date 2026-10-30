package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.gasolineras.core.platform.rememberReduceMotion
import com.example.gasolineras.features.explore.ui.components.blockTouches

/**
 * The header stepping aside while a detail fills the sheet (A-16, [headerVisible]): it fades and moves up by its own
 * height with the theme's spatial spring; with "reduce motion" it only fades. Away, neither touches nor TalkBack reach
 * it.
 */
@Composable
internal fun headerStepAside(shown: Boolean): Modifier {
    val presence by animateFloatAsState(if (shown) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec())
    val slide = !rememberReduceMotion()
    val layer = Modifier.graphicsLayer {
        alpha = presence.coerceIn(0f, 1f)
        if (slide) translationY = -(1f - presence) * size.height
    }
    return if (shown) layer else layer.clearAndSetSemantics {}.blockTouches()
}
