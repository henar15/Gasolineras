package com.example.gasolineras.features.explore.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Icon
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Margin for the load to start after tapping the pill; if it does not start, there was nothing to download. */
internal const val STARTUP_LOAD_WINDOW_MS = 300L
/** A shorter load shows no indicator. */
internal const val INDICATOR_DELAY_MS = 300L
/** An indicator that gets to be seen stays at least this long, so it does not flicker. */
internal const val MIN_INDICATOR_MS = 500L

/**
 * true only if [busy] lasts longer than [INDICATOR_DELAY_MS]; once visible it stays at least [MIN_INDICATOR_MS]. The
 * effect only decides the state (coroutine clock); the indicator animation is driven by the MotionScheme specs, so it
 * remains interruptible.
 */
@Composable
internal fun rememberLoadVisible(busy: Boolean): State<Boolean> {
    val visible = remember { mutableStateOf(false) }
    var from by remember { mutableStateOf<TimeMark?>(null) }
    LaunchedEffect(busy) {
        if (busy) {
            if (!visible.value) {
                delay(INDICATOR_DELAY_MS)
                from = TimeSource.Monotonic.markNow()
                visible.value = true
            }
        } else if (visible.value) {
            val seen = from?.elapsedNow()?.inWholeMilliseconds ?: MIN_INDICATOR_MS
            if (seen < MIN_INDICATOR_MS) delay(MIN_INDICATOR_MS - seen)
            visible.value = false
        }
    }
    return visible
}

/** Icon ⇄ loading indicator in the same gap: crossfade with scale from 0.9 (never from 0). */
internal fun <S> AnimatedContentTransitionScope<S>.loadIconCrossfade(expressive: MotionScheme): ContentTransform =
    (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.9f)) togetherWith
        (fadeOut(expressive.fastEffectsSpec()) + scaleOut(expressive.fastSpatialSpec(), targetScale = 0.9f)) using
        SizeTransform(clip = false)
