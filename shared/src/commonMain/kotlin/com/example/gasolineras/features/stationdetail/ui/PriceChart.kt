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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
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
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)
    val tooltipStyle = MaterialTheme.typography.labelMediumEmphasized.copy(color = colors.onSurface)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var selectedItem by remember(points) { mutableStateOf<Int?>(null) }

    // Y range rounded to cents, with a margin so the line does not touch the edges.
    val minimum = floor(points.minOf { it.price } * 100 - 1) / 100
    val maximum = ceil(points.maxOf { it.price } * 100 + 1) / 100
    val summary = accessibleSummary(points, fuel)

    val labels = rememberChartLabels(points, minimum, maximum, axisStyle, tooltipStyle, measurer)
    val axisGapPx = with(density) { AXIS_GAP.toPx() }
    val minLeft = with(density) { LEFT_AXIS.toPx() }
    val leftPx = maxOf(minLeft, (labels.yLabels.maxOfOrNull { it.size.width } ?: 0) + axisGapPx)
    val upPx = maxOf(with(density) { TOP_PADDING.toPx() }, labels.tooltipHeight + axisGapPx)
    val minBottom = with(density) { BOTTOM_AXIS.toPx() }
    val bottomPx = maxOf(minBottom, maxOf(labels.firstDate.size.height, labels.lastDate.size.height) + axisGapPx)
    val strokePath = remember { Path() }
    val areaPath = remember { Path() }

    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(CHART_HEIGHT)
                // A-18: without a role the web accessibility layer leaves the node out; as an image it reads it.
                .clearAndSetSemantics {
                    contentDescription = summary
                    role = Role.Image
                }
                .pointerInput(points, leftPx) {
                    detectTapGestures { selectedItem = indexIn(it.x, size.width.toFloat(), leftPx, points.size) }
                }
                // Horizontal only: a vertical drag remains the scroll of the detail.
                .pointerInput(points, leftPx) {
                    detectHorizontalDragGestures { change, _ ->
                        selectedItem = indexIn(change.position.x, size.width.toFloat(), leftPx, points.size)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxWidth().height(CHART_HEIGHT)) {
                val down = size.height - bottomPx
                if (size.width <= leftPx || down <= upPx) return@Canvas
                val bounds = ChartBounds(leftPx, upPx, down, axisGapPx, minimum, maximum)
                drawChartGrid(grid, labels, bounds)
                drawChartSeries(points, line, strokePath, areaPath, bounds)
                val index = selectedItem ?: points.lastIndex
                val tooltip = measurer.measure(
                    "${shortDate(points[index])} · ${formatDecimal(points[index].price, 3)} €",
                    tooltipStyle
                )
                drawChartPoint(points, index, selectedItem != null, line, grid, background, tooltip, bounds)
            }
        }
    }
}

private class ChartLabels(
    val yLabels: List<TextLayoutResult>,
    val firstDate: TextLayoutResult,
    val lastDate: TextLayoutResult,
    val tooltipHeight: Int
)

private class ChartBounds(
    val left: Float,
    val up: Float,
    val down: Float,
    val gap: Float,
    val minimum: Double,
    val maximum: Double
) {
    fun x(size: androidx.compose.ui.geometry.Size, index: Int, count: Int): Float =
        left + (size.width - left) * index / (count - 1)

    fun y(price: Double): Float =
        (down - (down - up) * ((price - minimum) / (maximum - minimum))).toFloat()
}

@Composable
private fun rememberChartLabels(
    points: List<PricePoint>,
    minimum: Double,
    maximum: Double,
    axisStyle: TextStyle,
    tooltipStyle: TextStyle,
    measurer: TextMeasurer
): ChartLabels = remember(points, minimum, maximum, axisStyle, tooltipStyle) {
    val yLabels = (0..2).map { k ->
        measurer.measure(formatDecimal(minimum + (maximum - minimum) * k / 2, 2), axisStyle)
    }
    val firstDate = measurer.measure(shortDate(points.first()), axisStyle)
    val lastDate = measurer.measure(shortDate(points.last()), axisStyle)
    val tooltipHeight = measurer.measure("00/00 · 0,000 €", tooltipStyle).size.height
    ChartLabels(yLabels, firstDate, lastDate, tooltipHeight)
}

private fun DrawScope.drawChartGrid(grid: Color, labels: ChartLabels, bounds: ChartBounds) {
    for (k in 0..2) {
        val value = bounds.minimum + (bounds.maximum - bounds.minimum) * k / 2
        val yy = bounds.y(value)
        drawLine(grid, Offset(bounds.left, yy), Offset(size.width, yy), strokeWidth = 1.dp.toPx())
        val label = labels.yLabels[k]
        val maxYe = (bounds.down - label.size.height).coerceAtLeast(0f)
        val ye = (yy - label.size.height / 2f).coerceIn(0f, maxYe)
        drawText(label, topLeft = Offset(0f, ye))
    }
    val dateY = (size.height - labels.firstDate.size.height).coerceAtLeast(bounds.down)
    drawText(labels.firstDate, topLeft = Offset(bounds.left, dateY))
    val lastX = (size.width - labels.lastDate.size.width).coerceAtLeast(bounds.left)
    if (lastX >= bounds.left + labels.firstDate.size.width + bounds.gap) {
        drawText(labels.lastDate, topLeft = Offset(lastX, dateY))
    }
}

private fun DrawScope.drawChartSeries(
    points: List<PricePoint>,
    line: Color,
    strokePath: Path,
    areaPath: Path,
    bounds: ChartBounds
) {
    strokePath.reset()
    points.forEachIndexed { i, p ->
        val px = bounds.x(size, i, points.size)
        val py = bounds.y(p.price)
        if (i == 0) strokePath.moveTo(px, py) else strokePath.lineTo(px, py)
    }
    areaPath.reset()
    areaPath.addPath(strokePath)
    areaPath.lineTo(bounds.x(size, points.lastIndex, points.size), bounds.down)
    areaPath.lineTo(bounds.x(size, 0, points.size), bounds.down)
    areaPath.close()
    drawPath(
        areaPath,
        brush = Brush.verticalGradient(
            colors = listOf(line.copy(alpha = AREA_ALPHA), Color.Transparent),
            startY = bounds.up,
            endY = bounds.down
        )
    )
    drawPath(
        strokePath, line,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawChartPoint(
    points: List<PricePoint>,
    index: Int,
    showGuide: Boolean,
    line: Color,
    grid: Color,
    background: Color,
    tooltip: TextLayoutResult,
    bounds: ChartBounds
) {
    val center = Offset(bounds.x(size, index, points.size), bounds.y(points[index].price))
    if (showGuide) {
        drawLine(grid, Offset(center.x, bounds.up), Offset(center.x, bounds.down), strokeWidth = 1.dp.toPx())
    }
    drawCircle(background, radius = 6.dp.toPx(), center = center) // 2 dp ring
    drawCircle(line, radius = 4.dp.toPx(), center = center)
    val maxTx = (size.width - tooltip.size.width).coerceAtLeast(bounds.left)
    val tx = (center.x - tooltip.size.width / 2f).coerceIn(bounds.left, maxTx)
    drawText(tooltip, topLeft = Offset(tx, 0f))
}

private val LEFT_AXIS = 36.dp
private val CHART_HEIGHT = 140.dp
private val TOP_PADDING = 22.dp
private val BOTTOM_AXIS = 18.dp
private val AXIS_GAP = 4.dp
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
internal fun indexIn(x: Float, width: Float, left: Float, n: Int): Int {
    if (n <= 1 || width <= left) return 0
    val rel = ((x - left) / (width - left)).coerceIn(0f, 1f)
    return round(rel * (n - 1)).toInt()
}
