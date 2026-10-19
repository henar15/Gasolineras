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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.spokenPrice
import com.example.gasolineras.features.stationdetail.data.PricePoint
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

/**
 * Evolucion del precio: una sola serie, asi que sin leyenda (el titulo de la tarjeta la nombra).
 * Linea de 2 dp en el primario, rejilla de tres lineas finas en tonos de superficie, textos en tinta de
 * texto (nunca en el color de la serie) y punto final de 8 dp con anillo del color de fondo.
 * El eje Y no empieza en cero a proposito: aqui interesan variaciones de centimos.
 * Tocar o arrastrar muestra una guia vertical con la fecha y el precio de ese punto.
 */
@Composable
fun PriceChart(points: List<PricePoint>, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    val colors = MaterialTheme.colorScheme
    val line = colors.primary
    val grid = colors.outlineVariant
    val background = colors.surfaceContainerLow
    val ink = colors.onSurfaceVariant
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = ink)
    val tooltipStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurface, fontWeight = FontWeight.Bold)
    val measurer = rememberTextMeasurer()
    var selectedItem by remember(points) { mutableStateOf<Int?>(null) }

    // Rango Y redondeado a centimos, con margen para que la linea no toque los bordes.
    val minimum = floor(points.minOf { it.price } * 100 - 1) / 100
    val maximum = ceil(points.maxOf { it.price } * 100 + 1) / 100
    val summary = accessibleSummary(points)

    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clearAndSetSemantics { contentDescription = summary }
                .pointerInput(points) {
                    detectTapGestures { selectedItem = indexIn(it.x, size.width.toFloat(), LEFT_AXIS.toPx(), points.size) }
                }
                // Solo horizontal: un arrastre vertical sigue siendo el scroll de la ficha.
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        selectedItem = indexIn(change.position.x, size.width.toFloat(), LEFT_AXIS.toPx(), points.size)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxWidth().height(140.dp)) {
                val left = LEFT_AXIS.toPx()
                val up = 22.dp.toPx() // hueco para el tooltip
                val down = size.height - 4.dp.toPx()
                fun x(i: Int) = left + (size.width - left) * i / (points.size - 1)
                fun y(p: Double) = (down - (down - up) * ((p - minimum) / (maximum - minimum))).toFloat()

                // Rejilla: tres lineas finas continuas (nunca discontinuas) con su valor.
                for (k in 0..2) {
                    val value = minimum + (maximum - minimum) * k / 2
                    val yy = y(value)
                    drawLine(grid, Offset(left, yy), Offset(size.width, yy), strokeWidth = 1.dp.toPx())
                    // Etiqueta centrada en su linea pero sin salirse del lienzo (la de abajo se cortaba).
                    val axisMeasurement = measurer.measure(formatDecimal(value, 2), axisStyle)
                    val ye = (yy - axisMeasurement.size.height / 2f).coerceIn(0f, size.height - axisMeasurement.size.height)
                    drawText(axisMeasurement, topLeft = Offset(0f, ye))
                }

                val strokeData = Path().apply {
                    points.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.price)) else lineTo(x(i), y(p.price)) }
                }
                drawPath(
                    strokeData, line,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Punto destacado: el tocado o, si no hay, el ultimo (precio de hoy).
                val i = selectedItem ?: points.lastIndex
                val center = Offset(x(i), y(points[i].price))
                if (selectedItem != null) {
                    drawLine(grid, Offset(center.x, up), Offset(center.x, down), strokeWidth = 1.dp.toPx())
                }
                drawCircle(background, radius = 6.dp.toPx(), center = center) // anillo de 2 dp
                drawCircle(line, radius = 4.dp.toPx(), center = center)

                val text = "${shortDate(points[i])} \u00b7 ${formatDecimal(points[i].price, 3)} \u20ac"
                val measurement = measurer.measure(text, tooltipStyle)
                val tx = (center.x - measurement.size.width / 2).coerceIn(left, size.width - measurement.size.width)
                drawText(measurement, topLeft = Offset(tx, 0f))
            }
        }
    }
}

private val LEFT_AXIS = 36.dp


private fun shortDate(p: PricePoint) =
    "${p.date.day}/${p.date.month.ordinal + 1}"

/** Lo que TalkBack dice de la grafica: tendencia, extremos y precio actual. */
private fun accessibleSummary(points: List<PricePoint>): String {
    val firstItem = points.first()
    val last = points.last()
    val diff = last.price - firstItem.price
    val trend = when {
        abs(diff) < 0.005 -> "estable"
        diff < 0 -> "ha bajado ${formatDecimal(-diff, 3)} euros"
        else -> "ha subido ${formatDecimal(diff, 3)} euros"
    }
    val min = points.minBy { it.price }
    val max = points.maxBy { it.price }
    return "Evoluci\u00f3n del precio desde el ${shortDate(firstItem)}: $trend. " +
        "M\u00ednimo ${spokenPrice(min.price)} el ${shortDate(min)}, " +
        "m\u00e1ximo ${spokenPrice(max.price)} el ${shortDate(max)}."
}

/** Punto mas cercano a la coordenada x del toque. */
private fun indexIn(x: Float, width: Float, left: Float, n: Int): Int {
    val rel = ((x - left) / (width - left)).coerceIn(0f, 1f)
    return round(rel * (n - 1)).toInt()
}
