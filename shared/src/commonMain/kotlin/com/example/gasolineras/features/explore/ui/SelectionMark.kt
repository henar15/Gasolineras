package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.platform.rememberReduceMotion
import kotlin.math.roundToInt

private val MARK_WIDTH = 4.dp

/** Where the marked row sits in the viewport. */
private data class MarkTarget(val top: Float, val height: Int)

/**
 * A 4 dp bar on the leading edge of the marked row. It slides to the new row when the selection changes and follows
 * the row while the list scrolls; with "reduce motion" it jumps. If the row is not on screen nothing is drawn.
 */
@Composable
internal fun SelectionMark(
    listState: LazyListState,
    selectedKey: String?,
    startPadding: Dp,
    modifier: Modifier = Modifier
) {
    val target by remember(listState, selectedKey) {
        derivedStateOf {
            selectedKey?.let { key ->
                listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
                    ?.let { MarkTarget(it.offset.toFloat(), it.size) }
            }
        }
    }
    val current = target ?: return
    val top = remember { Animatable(current.top) }
    val slide = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val reduceMotion = rememberReduceMotion()
    // While the bar slides to a new row it ignores the scroll; afterwards it follows it.
    var following by remember { mutableStateOf(true) }
    LaunchedEffect(selectedKey) {
        following = false
        if (reduceMotion) top.snapTo(current.top) else top.animateTo(current.top, slide)
        following = true
    }
    LaunchedEffect(current.top, following) {
        if (following) top.animateTo(current.top, snap())
    }
    val height = with(LocalDensity.current) { current.height.toDp() }
    Box(
        modifier
            .offset { IntOffset(0, top.value.roundToInt()) }
            .offset(x = startPadding)
            .size(MARK_WIDTH, height)
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
    )
}
