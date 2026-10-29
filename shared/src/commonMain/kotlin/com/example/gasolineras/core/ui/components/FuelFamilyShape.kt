package com.example.gasolineras.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.example.gasolineras.core.domain.FuelFamily
import com.example.gasolineras.core.platform.rememberReduceMotion
import com.example.gasolineras.core.theme.LocalFuelFamilyColors

/** The shapes of the European fuel label on every nozzle (Directive 2014/94/EU). */
enum class FamilyShape { CIRCLE, SQUARE, DIAMOND }

/** The label shape of a family; [FuelFamily.OTHER] is not on the label and has none. */
val FuelFamily.shape: FamilyShape?
    get() = when (this) {
        FuelFamily.GASOLINE -> FamilyShape.CIRCLE
        FuelFamily.DIESEL -> FamilyShape.SQUARE
        FuelFamily.GAS -> FamilyShape.DIAMOND
        FuelFamily.OTHER -> null
    }

private fun FamilyShape.polygon(): RoundedPolygon = when (this) {
    FamilyShape.CIRCLE -> MaterialShapes.Circle
    FamilyShape.SQUARE -> MaterialShapes.Square
    FamilyShape.DIAMOND -> MaterialShapes.Diamond
}

/**
 * The label shape of [family], filled with its panel color. When the family changes the shape morphs into the new one;
 * a change inside the family (95 E5 to 98 E5) keeps it still, and with "reduce motion" it jumps. A family without a
 * shape draws nothing and takes no space. Decorative: the fuel name is always written next to it.
 */
@Composable
fun FuelFamilyShape(family: FuelFamily, size: Dp, modifier: Modifier = Modifier) {
    val target = family.shape ?: return
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val reduceMotion = rememberReduceMotion()
    LaunchedEffect(target) {
        if (target == to) return@LaunchedEffect
        // An interrupted morph starts again from the shape it was heading to.
        from = to
        to = target
        progress.snapTo(0f)
        if (reduceMotion) progress.snapTo(1f) else progress.animateTo(1f, spec)
    }
    val colors = LocalFuelFamilyColors.current[family]
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val fill by animateColorAsState(colors.panelStart, effects)
    val outline by animateColorAsState(colors.panelOutline, effects)
    Box(
        modifier
            .size(size)
            .drawWithCache {
                val morph = Morph(from.polygon(), to.polygon())
                val stroke = OUTLINE_WIDTH.toPx()
                // The polygons live in a unit square: scale them to the box, inset by half the outline.
                val scale = Matrix().apply {
                    translate(stroke / 2, stroke / 2)
                    scale(this@drawWithCache.size.width - stroke, this@drawWithCache.size.height - stroke)
                }
                onDrawBehind {
                    val path = morph.toPath(progress.value).apply { transform(scale) }
                    drawPath(path, fill)
                    drawPath(path, outline, style = Stroke(stroke))
                }
            }
    )
}

private val OUTLINE_WIDTH = 1.5.dp
