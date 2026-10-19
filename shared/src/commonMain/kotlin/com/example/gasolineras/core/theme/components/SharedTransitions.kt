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
 * Pareja de ámbitos para una transición compartida. Van siempre juntos: un sharedBounds con el
 * SharedTransitionScope de un layout y el AnimatedVisibilityScope de otro no casa nunca.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Immutable
class SharedScope(
    val transitionValue: SharedTransitionScope,
    val visibilityState: AnimatedVisibilityScope
)

/**
 * Ámbito del AnimatedContent del sheet (lista ↔ ficha), con su propio SharedTransitionLayout.
 * Null fuera del sheet: entonces se usa el de navegación ([ambitoNavegacion]).
 */
val LocalSheetAnimatedScope = staticCompositionLocalOf<SharedScope?> { null }

/** El ámbito de la navegación (tarjeta → DetalleScreen), si lo hay. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun navigationScope(): SharedScope? {
    val t = LocalSharedTransitionScope.current
    val v = LocalNavAnimatedVisibilityScope.current
    return remember(t, v) { if (t != null && v != null) SharedScope(t, v) else null }
}

/**
 * Contenedor que se transforma (tarjeta → cabecera de la ficha): límites con spring expressive,
 * el contenido cruza con effects. Sin ámbito no hace nada.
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
            // El contenido cambia a mitad de camino: el viejo se va en el primer tercio y el nuevo
            // entra cuando el contenedor ya casi ha llegado (sin texto viejo y nuevo superpuestos).
            enter = fadeIn(tween(ENTER_MS, delayMillis = EXIT_MS, easing = LinearOutSlowInEasing)),
            exit = fadeOut(tween(EXIT_MS, easing = FastOutLinearInEasing)),
            boundsTransform = { _, _ -> expressive.defaultSpatialSpec<Rect>() },
            resizeMode = RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(shape)
        )
    }
}

/** Salida del contenido del contenedor (~30 % del spring default expressive, ~325 ms). */
private const val EXIT_MS = 100
private const val ENTER_MS = 180

/** El mismo elemento en los dos lados (el logo): solo se escala y se mueve. */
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
