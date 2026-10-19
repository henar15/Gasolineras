package com.example.gasolineras.ui.componentes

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
import com.example.gasolineras.ui.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.ui.theme.LocalSharedTransitionScope

/**
 * Pareja de ámbitos para una transición compartida. Van siempre juntos: un sharedBounds con el
 * SharedTransitionScope de un layout y el AnimatedVisibilityScope de otro no casa nunca.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Immutable
class AmbitoCompartido(
    val transicion: SharedTransitionScope,
    val visibilidad: AnimatedVisibilityScope
)

/**
 * Ámbito del AnimatedContent del sheet (lista ↔ ficha), con su propio SharedTransitionLayout.
 * Null fuera del sheet: entonces se usa el de navegación ([ambitoNavegacion]).
 */
val LocalSheetAnimatedScope = staticCompositionLocalOf<AmbitoCompartido?> { null }

/** El ámbito de la navegación (tarjeta → DetalleScreen), si lo hay. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ambitoNavegacion(): AmbitoCompartido? {
    val t = LocalSharedTransitionScope.current
    val v = LocalNavAnimatedVisibilityScope.current
    return remember(t, v) { if (t != null && v != null) AmbitoCompartido(t, v) else null }
}

/**
 * Contenedor que se transforma (tarjeta → cabecera de la ficha): límites con spring expressive,
 * el contenido cruza con effects. Sin ámbito no hace nada.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.limitesCompartidos(clave: String, ambito: AmbitoCompartido?, forma: Shape = RectangleShape): Modifier {
    if (ambito == null) return this
    val expressive = remember { MotionScheme.expressive() }
    return with(ambito.transicion) {
        this@limitesCompartidos.sharedBounds(
            sharedContentState = rememberSharedContentState(key = clave),
            animatedVisibilityScope = ambito.visibilidad,
            // El contenido cambia a mitad de camino: el viejo se va en el primer tercio y el nuevo
            // entra cuando el contenedor ya casi ha llegado (sin texto viejo y nuevo superpuestos).
            enter = fadeIn(tween(ENTRADA_MS, delayMillis = SALIDA_MS, easing = LinearOutSlowInEasing)),
            exit = fadeOut(tween(SALIDA_MS, easing = FastOutLinearInEasing)),
            boundsTransform = { _, _ -> expressive.defaultSpatialSpec<Rect>() },
            resizeMode = RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(forma)
        )
    }
}

/** Salida del contenido del contenedor (~30 % del spring default expressive, ~325 ms). */
private const val SALIDA_MS = 100
private const val ENTRADA_MS = 180

/** El mismo elemento en los dos lados (el logo): solo se escala y se mueve. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.elementoCompartido(clave: String, ambito: AmbitoCompartido?): Modifier {
    if (ambito == null) return this
    val expressive = remember { MotionScheme.expressive() }
    return with(ambito.transicion) {
        this@elementoCompartido.sharedElement(
            sharedContentState = rememberSharedContentState(key = clave),
            animatedVisibilityScope = ambito.visibilidad,
            boundsTransform = { _, _ -> expressive.defaultSpatialSpec<Rect>() }
        )
    }
}
