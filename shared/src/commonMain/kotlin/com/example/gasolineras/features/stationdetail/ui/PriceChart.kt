package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.ui.components.spokenPrice
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.chart_summary
import com.example.gasolineras.resources.chart_trend_down
import com.example.gasolineras.resources.chart_trend_stable
import com.example.gasolineras.resources.chart_trend_up
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round
import org.jetbrains.compose.resources.stringResource

/**
 * Price evolution: a single series, so no legend (the card title names it). 2 dp line in the primary, grid of three
 * thin lines in surface tones, texts in text ink (never in the series color) and an 8 dp end point with a ring of the
 * background color. The Y axis does not start at zero on purpose: here variations of cents matter. Tapping or
 * dragging shows a vertical guide with the date and price of that point.
 */
@Composable
fun PriceChart(points: List<PricePoint>, fuel: FuelType, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    val colors = MaterialTheme.colorScheme
    val line = colors.primary
    val grid = colors.outlineVariant
    val background = colors.surfaceContainerLow
    val ink = colors.onSurfaceVariant
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = ink)
    val tooltipStyle = MaterialTheme.typography.labelMediumEmphasized.copy(color = colors.onSurface)
    val measurer = rememberTextMeasurer()
    var selectedItem by remember(points) { mutableStateOf<Int?>(null) }

    // Y range rounded to cents, with a margin so the line does not touch the edges.
    val minimum = floor(points.minOf { it.price } * 100 - 1) / 100
    val maximum = ceil(points.maxOf { it.price } * 100 + 1) / 100
    val summary = accessibleSummary(points, fuel)

    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                // A-18: without a role the web accessibility layer leaves the node out; as an image it reads the summary.
                .clearAndSetSemantics {
                    contentDescription = summary
                    role = Role.Image
                }
                .pointerInput(points) {
                    detectTapGestures { selectedItem = indexIn(it.x, size.width.toFloat(), LEFT_AXIS.toPx(), points.size) }
                }
                // Horizontal only: a vertical drag remains the scroll of the detail.
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        selectedItem = indexIn(change.position.x, size.width.toFloat(), LEFT_AXIS.toPx(), points.size)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxWidth().height(CHART_HEIGHT)) {
                val left = LEFT_AXIS.toPx()
                val up = TOP_PADDING.toPx()
                val down = size.height - BOTTOM_AXIS.toPx()
                fun x(i: Int) = left + (size.width - left) * i / (points.size - 1)
                fun y(p: Double) = (down - (down - up) * ((p - minimum) / (maximum - minimum))).toFloat()

                // Grid: three continuous thin lines (never dashed) with their value.
                for (k in 0..2) {
                    val value = minimum + (maximum - minimum) * k / 2
                    val yy = y(value)
                    drawLine(grid, Offset(left, yy), Offset(size.width, yy), strokeWidth = 1.dp.toPx())
                    // Label centered on its line but without leaving the canvas (the bottom one was cut off).
                    val axisMeasurement = measurer.measure(formatDecimal(value, 2), axisStyle)
                    val ye = (yy - axisMeasurement.size.height / 2f).coerceIn(0f, down - axisMeasurement.size.height)
                    drawText(axisMeasurement, topLeft = Offset(0f, ye))
                }

                val strokeData = Path().apply {
                    points.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.price)) else lineTo(x(i), y(p.price)) }
                }
                val areaPath = Path().apply {
                    addPath(strokeData)
                    lineTo(x(points.lastIndex), down)
                    lineTo(x(0), down)
                    close()
                }
                drawPath(
                    areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(line.copy(alpha = AREA_ALPHA), Color.Transparent),
                        startY = up,
                        endY = down
                    )
                )
                drawPath(
                    strokeData, line,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val firstDate = measurer.measure(shortDate(points.first()), axisStyle)
                val lastDate = measurer.measure(shortDate(points.last()), axisStyle)
                val dateY = size.height - firstDate.size.height
                drawText(firstDate, topLeft = Offset(left, dateY))
                drawText(lastDate, topLeft = Offset(size.width - lastDate.size.width, dateY))

                // Highlighted point: the touched one or, if none, the last (today's price).
                val i = selectedItem ?: points.lastIndex
                val center = Offset(x(i), y(points[i].price))
                if (selectedItem != null) {
                    drawLine(grid, Offset(center.x, up), Offset(center.x, down), strokeWidth = 1.dp.toPx())
                }
                drawCircle(background, radius = 6.dp.toPx(), center = center) // 2 dp ring
                drawCircle(line, radius = 4.dp.toPx(), center = center)

                val text = "${shortDate(points[i])} · ${formatDecimal(points[i].price, 3)} €"
                val measurement = measurer.measure(text, tooltipStyle)
                val tx = (center.x - measurement.size.width / 2).coerceIn(left, size.width - measurement.size.width)
                drawText(measurement, topLeft = Offset(tx, 0f))
            }
        }
    }
}

private val LEFT_AXIS = 36.dp
private val CHART_HEIGHT = 140.dp
private val TOP_PADDING = 22.dp
private val BOTTOM_AXIS = 18.dp
private const val AREA_ALPHA = 0.16f


private fun shortDate(p: PricePoint) =
    "${p.date.day}/${p.date.month.ordinal + 1}"

/** What TalkBack says about the chart: trend, extremes and current price. */
@Composable
private fun accessibleSummary(points: List<PricePoint>, fuel: FuelType): String {
    val firstItem = points.first()
    val diff = points.last().price - firstItem.price
    val trend = when {
        abs(diff) < 0.005 -> stringResource(Res.string.chart_trend_stable)
        diff < 0 -> stringResource(Res.string.chart_trend_down, formatDecimal(-diff, 3))
        else -> stringResource(Res.string.chart_trend_up, formatDecimal(diff, 3))
    }
    val min = points.minBy { it.price }
    val max = points.maxBy { it.price }
    return stringResource(
        Res.string.chart_summary,
        shortDate(firstItem),
        trend,
        spokenPrice(min.price, fuel),
        shortDate(min),
        spokenPrice(max.price, fuel),
        shortDate(max)
    )
}

/** Point closest to the x coordinate of the touch. */
private fun indexIn(x: Float, width: Float, left: Float, n: Int): Int {
    val rel = ((x - left) / (width - left)).coerceIn(0f, 1f)
    return round(rel * (n - 1)).toInt()
}
