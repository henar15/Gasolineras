package com.example.gasolineras.core.theme.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.RemeasureToBounds
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import com.example.gasolineras.core.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.core.theme.LocalSharedTransitionScope

/**
 * Pair of scopes for a shared transition. They always go together: a sharedBounds with the SharedTransitionScope of
 * one layout and the AnimatedVisibilityScope of another never matches.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Immutable
class SharedScope(
    val transitionValue: SharedTransitionScope,
    val visibilityState: AnimatedVisibilityScope
)

/**
 * Scope of the sheet AnimatedContent (list ↔ detail), with its own SharedTransitionLayout. Null outside the sheet:
 * then the navigation one is used ([navigationScope]).
 */
val LocalSheetAnimatedScope = staticCompositionLocalOf<SharedScope?> { null }

/** The navigation scope (card → DetailScreen), if there is one. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun navigationScope(): SharedScope? {
    val t = LocalSharedTransitionScope.current
    val v = LocalNavAnimatedVisibilityScope.current
    return remember(t, v) { if (t != null && v != null) SharedScope(t, v) else null }
}

/**
 * Container that transforms (card → detail header): bounds with an expressive spring, the content crosses with
 * effects. Without a scope it does nothing.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedLimits(key: String, scope: SharedScope?, shape: Shape = RectangleShape): Modifier {
    if (scope == null) return this
    val expressive = remember { MotionScheme.expressive() }
    return with(scope.transitionValue) {
        this@sharedLimits.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = scope.visibilityState,
            // The content changes halfway: the old one leaves in the first third and the new one enters when the
            // container has almost arrived (no old and new text overlapping).
            enter = fadeIn(tween(ENTER_MS, delayMillis = EXIT_MS, easing = LinearOutSlowInEasing)),
            exit = fadeOut(tween(EXIT_MS, easing = FastOutLinearInEasing)),
            boundsTransform = { _, _ -> expressive.defaultSpatialSpec<Rect>() },
            resizeMode = RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(shape)
        )
    }
}

/** Exit of the container content (~30 % of the default expressive spring, ~325 ms). */
private const val EXIT_MS = 100
private const val ENTER_MS = 180

/** The same element on both sides (the logo): it is only scaled and moved. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedItem(key: String, scope: SharedScope?): Modifier {
    if (scope == null) return this
    val expressive = remember { MotionScheme.expressive() }
    return with(scope.transitionValue) {
        this@sharedItem.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = scope.visibilityState,
            boundsTransform = { _, _ -> expressive.defaultSpatialSpec<Rect>() }
        )
    }
}
