package com.example.gasolineras.core.theme.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

enum class SheetAnchor {
    EXPANDED,
    HALF,
    PEEK
}

/** Calcula los valores de coordenada Y (offset en px desde el borde superior) para cada anclaje. */
@OptIn(ExperimentalFoundationApi::class)
fun computeSheetAnchors(
    totalHeight: Float,
    peekHeight: Float,
    topBarHeight: Float
): DraggableAnchors<SheetAnchor> {
    val yPeek = (totalHeight - peekHeight).coerceAtLeast(0f)
    val yExpanded = topBarHeight.coerceIn(0f, yPeek)
    val yHalf = (totalHeight * 0.5f).coerceIn(yExpanded, yPeek)
    return DraggableAnchors {
        SheetAnchor.EXPANDED at yExpanded
        SheetAnchor.HALF at yHalf
        SheetAnchor.PEEK at yPeek
    }
}

/**
 * El sheet mide (altoTotal - yExpanded) y se coloca pegado abajo; el offset de los anclajes se mide
 * desde arriba de la pantalla, así que el desplazamiento visual es la diferencia.
 */
internal fun visualOffset(anchorOffset: Float, yExpanded: Float): Int =
    (anchorOffset - yExpanded).roundToInt().coerceAtLeast(0)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberBottomSheet3AnchorsState(
    initialValue: SheetAnchor = SheetAnchor.PEEK,
    animationSpec: AnimationSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 400f)
): AnchoredDraggableState<SheetAnchor> {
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
    state: AnchoredDraggableState<SheetAnchor>,
    totalHeight: Dp,
    peekHeight: Dp = 100.dp,
    topBarHeight: Dp = 140.dp,
    modifier: Modifier = Modifier,
    sheetContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val totalPx = with(density) { totalHeight.toPx() }
    val peekPx = with(density) { peekHeight.toPx() }
    val topBarPx = with(density) { topBarHeight.toPx() }

    val sheetAnchors = remember(totalPx, peekPx, topBarPx) { computeSheetAnchors(totalPx, peekPx, topBarPx) }
    val yExpanded = sheetAnchors.positionOf(SheetAnchor.EXPANDED)
    // Conservar el destino: por defecto se toma el ancla más cercana y una animación a PEEK en curso
    // (al tocar un pin) se redirigiría a HALF cuando el peek cambia de alto.
    LaunchedEffect(sheetAnchors) { state.updateAnchors(sheetAnchors, state.targetValue) }

    // Arrastre del sheet por sus dos vías: el propio sheet (asa, cabecera) y la lista anidada.
    val dragInteraction = remember { MutableInteractionSource() }
    val directDrag by dragInteraction.collectIsDraggedAsState()
    var nestedDrag by remember { mutableStateOf(false) }
    val dragging = directDrag || nestedDrag

    val nestedScrollConnection = remember(state) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                return if (delta < 0) {
                    val consumed = state.dispatchRawDelta(delta)
                    if (consumed != 0f && source == NestedScrollSource.UserInput) nestedDrag = true
                    Offset(0f, consumed)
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
                    val consumed = state.dispatchRawDelta(delta)
                    if (consumed != 0f && source == NestedScrollSource.UserInput) nestedDrag = true
                    Offset(0f, consumed)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                // El dedo se ha levantado: el asa vuelve aunque el fling se cancele.
                nestedDrag = false
                val toFling = available.y
                val yExpanded = if (state.anchors.size > 0) state.anchors.positionOf(SheetAnchor.EXPANDED) else 0f
                val notAtTop = state.offset > yExpanded + 1f
                return if (toFling < 0 && notAtTop) {
                    state.settle(toFling)
                    available
                } else {
                    Velocity.Zero
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                nestedDrag = false
                try {
                    state.settle(available.y)
                } finally {
                    nestedDrag = false
                }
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
                val y = if (state.anchors.size > 0) state.requireOffset() else sheetAnchors.positionOf(state.currentValue)
                IntOffset(0, visualOffset(y, yExpanded))
            }
            .anchoredDraggable(state, Orientation.Vertical, interactionSource = dragInteraction)
            .nestedScroll(nestedScrollConnection)
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Asa M3 expresiva: mientras se arrastra crece y se oscurece; al soltar vuelve.
            // Ancho y alto con spring fast spatial (expressive), color con effects. El hueco es fijo
            // (24 dp, como ALTO_ASA): el asa crece dentro sin mover el contenido.
            val expressive = remember { MotionScheme.expressive() }
            val handleWidth by animateDpAsState(if (dragging) 48.dp else 36.dp, expressive.fastSpatialSpec())
            val handleHeight by animateDpAsState(if (dragging) 5.dp else 4.dp, expressive.fastSpatialSpec())
            val handleColor by animateColorAsState(
                if (dragging) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                expressive.fastEffectsSpec()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = handleWidth, height = handleHeight)
                        .clip(CircleShape)
                        .background(handleColor)
                )
            }
            sheetContent()
        }
    }
}
