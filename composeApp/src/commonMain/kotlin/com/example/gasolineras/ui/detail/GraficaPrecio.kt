package com.example.gasolineras.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.gasolineras.data.repository.PuntoPrecio
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.precioHablado
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Evolucion del precio: una sola serie, asi que sin leyenda (el titulo de la tarjeta la nombra).
 * Linea de 2 dp en el primario, rejilla de tres lineas finas en tonos de superficie, textos en tinta de
 * texto (nunca en el color de la serie) y punto final de 8 dp con anillo del color de fondo.
 * El eje Y no empieza en cero a proposito: aqui interesan variaciones de centimos.
 * Tocar o arrastrar muestra una guia vertical con la fecha y el precio de ese punto.
 */
@Composable
fun GraficaPrecio(puntos: List<PuntoPrecio>, modifier: Modifier = Modifier) {
    if (puntos.size < 2) return
    val colores = MaterialTheme.colorScheme
    val linea = colores.primary
    val rejilla = colores.outlineVariant
    val fondo = colores.surfaceContainerLow
    val tinta = colores.onSurfaceVariant
    val estiloEje = MaterialTheme.typography.labelSmall.copy(color = tinta)
    val estiloTooltip = MaterialTheme.typography.labelMedium.copy(color = colores.onSurface, fontWeight = FontWeight.Bold)
    val medidor = rememberTextMeasurer()
    var seleccionado by remember(puntos) { mutableStateOf<Int?>(null) }

    // Rango Y redondeado a centimos, con margen para que la linea no toque los bordes.
    val minimo = floor(puntos.minOf { it.precio } * 100 - 1) / 100
    val maximo = ceil(puntos.maxOf { it.precio } * 100 + 1) / 100
    val resumen = resumenAccesible(puntos)

    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clearAndSetSemantics { contentDescription = resumen }
                .pointerInput(puntos) {
                    fun indice(x: Float): Int {
                        val ancho = size.width - EJE_IZQ.toPx()
                        val rel = ((x - EJE_IZQ.toPx()) / ancho).coerceIn(0f, 1f)
                        return (rel * (puntos.size - 1)).let { kotlin.math.round(it).toInt() }
                    }
                    detectTapGestures { seleccionado = indice(it.x) }
                }
                .pointerInput(puntos) {
                    detectDragGestures(
                        onDragEnd = { },
                        onDrag = { cambio, _ ->
                            val ancho = size.width - EJE_IZQ.toPx()
                            val rel = ((cambio.position.x - EJE_IZQ.toPx()) / ancho).coerceIn(0f, 1f)
                            seleccionado = kotlin.math.round(rel * (puntos.size - 1)).toInt()
                        }
                    )
                }
        ) {
            Canvas(Modifier.fillMaxWidth().height(140.dp)) {
                val izq = EJE_IZQ.toPx()
                val arriba = 22.dp.toPx() // hueco para el tooltip
                val abajo = size.height - 4.dp.toPx()
                fun x(i: Int) = izq + (size.width - izq) * i / (puntos.size - 1)
                fun y(p: Double) = (abajo - (abajo - arriba) * ((p - minimo) / (maximo - minimo))).toFloat()

                // Rejilla: tres lineas finas continuas (nunca discontinuas) con su valor.
                for (k in 0..2) {
                    val valor = minimo + (maximo - minimo) * k / 2
                    val yy = y(valor)
                    drawLine(rejilla, Offset(izq, yy), Offset(size.width, yy), strokeWidth = 1.dp.toPx())
                    etiqueta(medidor, formatearDecimal(valor, 2), estiloEje, Offset(0f, yy - 7.dp.toPx()))
                }

                val trazo = Path().apply {
                    puntos.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.precio)) else lineTo(x(i), y(p.precio)) }
                }
                drawPath(
                    trazo, linea,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Punto destacado: el tocado o, si no hay, el ultimo (precio de hoy).
                val i = seleccionado ?: puntos.lastIndex
                val centro = Offset(x(i), y(puntos[i].precio))
                if (seleccionado != null) {
                    drawLine(rejilla, Offset(centro.x, arriba), Offset(centro.x, abajo), strokeWidth = 1.dp.toPx())
                }
                drawCircle(fondo, radius = 6.dp.toPx(), center = centro) // anillo de 2 dp
                drawCircle(linea, radius = 4.dp.toPx(), center = centro)

                val texto = "${fechaCorta(puntos[i])} \u00b7 ${formatearDecimal(puntos[i].precio, 3)} \u20ac"
                val medida = medidor.measure(texto, estiloTooltip)
                val tx = (centro.x - medida.size.width / 2).coerceIn(izq, size.width - medida.size.width)
                drawText(medida, topLeft = Offset(tx, 0f))
            }
        }
    }
}

private val EJE_IZQ = 36.dp

private fun androidx.compose.ui.graphics.drawscope.DrawScope.etiqueta(
    medidor: TextMeasurer,
    texto: String,
    estilo: androidx.compose.ui.text.TextStyle,
    pos: Offset
) = drawText(medidor, texto, pos, estilo)

private fun fechaCorta(p: PuntoPrecio) =
    "${p.fecha.day}/${p.fecha.month.ordinal + 1}"

/** Lo que TalkBack dice de la grafica: tendencia, extremos y precio actual. */
private fun resumenAccesible(puntos: List<PuntoPrecio>): String {
    val primero = puntos.first()
    val ultimo = puntos.last()
    val dif = ultimo.precio - primero.precio
    val tendencia = when {
        abs(dif) < 0.005 -> "estable"
        dif < 0 -> "ha bajado ${formatearDecimal(-dif, 3)} euros"
        else -> "ha subido ${formatearDecimal(dif, 3)} euros"
    }
    val min = puntos.minBy { it.precio }
    val max = puntos.maxBy { it.precio }
    return "Evoluci\u00f3n del precio desde el ${fechaCorta(primero)}: $tendencia. " +
        "M\u00ednimo ${precioHablado(min.precio)} el ${fechaCorta(min)}, " +
        "m\u00e1ximo ${precioHablado(max.precio)} el ${fechaCorta(max)}."
}
