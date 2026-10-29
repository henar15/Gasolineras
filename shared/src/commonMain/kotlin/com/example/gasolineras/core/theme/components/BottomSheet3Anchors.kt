package com.example.gasolineras.core.theme.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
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
import androidx.compose.runtime.SideEffect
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

/**
 * Computes the Y coordinate values (offset in px from the top edge) for each anchor. A measure that is not a finite,
 * positive number (a frame while rotating, R1c) counts as zero, so every anchor is always a real position.
 */
@OptIn(ExperimentalFoundationApi::class)
fun computeSheetAnchors(
    totalHeight: Float,
    peekHeight: Float,
    topBarHeight: Float
): DraggableAnchors<SheetAnchor> {
    val total = totalHeight.finiteOrZero()
    val yPeek = (total - peekHeight.finiteOrZero()).coerceAtLeast(0f)
    val yExpanded = topBarHeight.finiteOrZero().coerceIn(0f, yPeek)
    val yHalf = (total * 0.5f).coerceIn(yExpanded, yPeek)
    return DraggableAnchors {
        SheetAnchor.EXPANDED at yExpanded
        SheetAnchor.HALF at yHalf
        SheetAnchor.PEEK at yPeek
    }
}

private fun Float.finiteOrZero(): Float = if (isFinite()) coerceAtLeast(0f) else 0f

/**
 * The sheet measures (totalHeight - yExpanded) and sits flush at the bottom; the anchor offset is measured from the
 * top of the screen, so the visual offset is the difference.
 */
internal fun visualOffset(anchorOffset: Float, yExpanded: Float): Int =
    (anchorOffset - yExpanded).roundToInt().coerceAtLeast(0)

@Composable
fun rememberBottomSheet3AnchorsState(
    initialValue: SheetAnchor = SheetAnchor.PEEK
): AnchoredDraggableState<SheetAnchor> = remember { AnchoredDraggableState(initialValue) }

/** The default way the sheet settles: a spring, a bit softer than critical. */
val DefaultSheetSettleSpec: AnimationSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 400f)

/** The sheet goes to the next anchor when it is pulled past half of the way. */
private const val SETTLE_THRESHOLD = 0.5f

/**
 * Lets go of the sheet with [velocity]: [fling] picks the anchor (the next one in the direction of the fling if it is
 * fast enough, otherwise the nearest past the threshold) and animates to it. It runs inside `anchoredDrag`, like the
 * modifier's own fling, so the state's value is updated when it ends.
 */
private suspend fun AnchoredDraggableState<SheetAnchor>.settleWith(fling: TargetedFlingBehavior, velocity: Float) {
    anchoredDrag {
        val scrollScope = object : ScrollScope {
            override fun scrollBy(pixels: Float): Float {
                val current = if (offset.isNaN()) 0f else offset
                val newOffset = (current + pixels).coerceIn(anchors.minPosition(), anchors.maxPosition())
                val consumed = newOffset - current
                dragTo(newOffset)
                return consumed
            }
        }
        with(fling) { scrollScope.performFling(velocity) }
    }
}

/** How the sheet settles when let go: to the next anchor if pulled past half of the way (or flung), animated. */
@Composable
private fun rememberSheetFling(
    state: AnchoredDraggableState<SheetAnchor>,
    animationSpec: AnimationSpec<Float>
): TargetedFlingBehavior = AnchoredDraggableDefaults.flingBehavior(
    state = state,
    positionalThreshold = { distance -> distance * SETTLE_THRESHOLD },
    animationSpec = animationSpec
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomSheet3Anclajes(
    state: AnchoredDraggableState<SheetAnchor>,
    totalHeight: Dp,
    /** From [computeSheetAnchors], computed by the caller in the same composition as whatever depends on them. */
    anchors: DraggableAnchors<SheetAnchor>,
    animationSpec: AnimationSpec<Float> = DefaultSheetSettleSpec,
    modifier: Modifier = Modifier,
    sheetContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val totalPx = with(density) { totalHeight.toPx() }

    val fling = rememberSheetFling(state, animationSpec)
    val sheetAnchors = anchors
    val yExpanded = sheetAnchors.positionOf(SheetAnchor.EXPANDED)
    // Applied after this composition and before the layout of the same frame (a LaunchedEffect would wait a frame).
    // Keep the destination: by default the nearest anchor is taken and an ongoing animation to PEEK (when tapping a
    // pin) would be redirected to HALF when the peek changes height.
    SideEffect { if (state.anchors != sheetAnchors) state.updateAnchors(sheetAnchors, state.targetValue) }

    // Sheet drag through its two paths: the sheet itself (handle, header) and the nested list.
    val dragInteraction = remember { MutableInteractionSource() }
    val directDrag by dragInteraction.collectIsDraggedAsState()
    var nestedDrag by remember { mutableStateOf(false) }
    val dragging = directDrag || nestedDrag

    val nestedScrollConnection = remember(state, fling) {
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
                // The finger has been lifted: the handle goes back even if the fling is cancelled.
                nestedDrag = false
                val toFling = available.y
                val yExpanded = if (state.anchors.size > 0) state.anchors.positionOf(SheetAnchor.EXPANDED) else 0f
                val notAtTop = state.offset > yExpanded + 1f
                return if (toFling < 0 && notAtTop) {
                    state.settleWith(fling, toFling)
                    available
                } else {
                    Velocity.Zero
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                nestedDrag = false
                try {
                    state.settleWith(fling, available.y)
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
            // It used to measure totalHeight: in EXPANDED the last yExpanded px were left off screen.
            .height(with(density) { (totalPx - yExpanded).toDp() })
            .offset {
                val y = if (state.anchors.size > 0) state.requireOffset() else sheetAnchors.positionOf(state.currentValue)
                IntOffset(0, visualOffset(y, yExpanded))
            }
            .anchoredDraggable(state, Orientation.Vertical, interactionSource = dragInteraction, flingBehavior = fling)
            .nestedScroll(nestedScrollConnection)
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Expressive M3 handle: it grows and darkens while dragged; it goes back on release. Width and height
            // with fast spatial spring (expressive), color with effects. The gap is fixed (24 dp, like
            // HANDLE_HEIGHT): the handle grows inside without moving the content.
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
