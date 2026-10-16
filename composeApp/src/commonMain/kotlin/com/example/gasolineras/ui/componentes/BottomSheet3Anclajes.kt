package com.example.gasolineras.ui.componentes
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

enum class AnclajeSheet {
    EXPANDED,
    HALF,
    PEEK
}

/** Calcula los valores de coordenada Y (offset en px desde el borde superior) para cada anclaje. */
@OptIn(ExperimentalFoundationApi::class)
fun calcularAnclajesSheet(
    altoTotal: Float,
    altoPeek: Float,
    altoTopBar: Float
): DraggableAnchors<AnclajeSheet> {
    val yPeek = (altoTotal - altoPeek).coerceAtLeast(0f)
    val yExpanded = altoTopBar.coerceIn(0f, yPeek)
    val yHalf = (altoTotal * 0.5f).coerceIn(yExpanded, yPeek)
    return DraggableAnchors {
        AnclajeSheet.EXPANDED at yExpanded
        AnclajeSheet.HALF at yHalf
        AnclajeSheet.PEEK at yPeek
    }
}

/**
 * El sheet mide (altoTotal - yExpanded) y se coloca pegado abajo; el offset de los anclajes se mide
 * desde arriba de la pantalla, así que el desplazamiento visual es la diferencia.
 */
internal fun desplazamientoVisual(offsetAnclaje: Float, yExpanded: Float): Int =
    (offsetAnclaje - yExpanded).roundToInt().coerceAtLeast(0)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberBottomSheet3AnclajesState(
    initialValue: AnclajeSheet = AnclajeSheet.PEEK,
    animationSpec: AnimationSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 400f)
): AnchoredDraggableState<AnclajeSheet> {
    val density = LocalDensity.current
    val decaySpec = remember { exponentialDecay<Float>() }
    return remember {
        AnchoredDraggableState(
            initialValue = initialValue,
            positionalThreshold = { distance: Float -> distance * 0.5f },
            velocityThreshold = { with(density) { 125.dp.toPx() } },
            snapAnimationSpec = animationSpec,
            decayAnimationSpec = decaySpec
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomSheet3Anclajes(
    estado: AnchoredDraggableState<AnclajeSheet>,
    altoTotal: Dp,
    altoPeek: Dp = 100.dp,
    altoTopBar: Dp = 140.dp,
    modifier: Modifier = Modifier,
    sheetContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val totalPx = with(density) { altoTotal.toPx() }
    val peekPx = with(density) { altoPeek.toPx() }
    val topBarPx = with(density) { altoTopBar.toPx() }

    val anclajes = remember(totalPx, peekPx, topBarPx) { calcularAnclajesSheet(totalPx, peekPx, topBarPx) }
    val yExpanded = anclajes.positionOf(AnclajeSheet.EXPANDED)
    // Conservar el destino: por defecto se toma el ancla más cercana y una animación a PEEK en curso
    // (al tocar un pin) se redirigiría a HALF cuando el peek cambia de alto.
    LaunchedEffect(anclajes) { estado.updateAnchors(anclajes, estado.targetValue) }

    val nestedScrollConnection = remember(estado) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                return if (delta < 0) {
                    val consumido = estado.dispatchRawDelta(delta)
                    Offset(0f, consumido)
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                return if (delta > 0) {
                    val consumido = estado.dispatchRawDelta(delta)
                    Offset(0f, consumido)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val toFling = available.y
                val yExpanded = if (estado.anchors.size > 0) estado.anchors.positionOf(AnclajeSheet.EXPANDED) else 0f
                val noEstaArriba = estado.offset > yExpanded + 1f
                return if (toFling < 0 && noEstaArriba) {
                    estado.settle(toFling)
                    available
                } else {
                    Velocity.Zero
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                estado.settle(available.y)
                return available
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            // Antes medía altoTotal: en EXPANDED los últimos yExpanded px quedaban fuera de pantalla.
            .height(with(density) { (totalPx - yExpanded).toDp() })
            .offset {
                val y = if (estado.anchors.size > 0) estado.requireOffset() else anclajes.positionOf(estado.currentValue)
                IntOffset(0, desplazamientoVisual(y, yExpanded))
            }
            .anchoredDraggable(estado, Orientation.Vertical)
            .nestedScroll(nestedScrollConnection)
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Drag handle central M3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
                )
            }
            sheetContent()
        }
    }
}
