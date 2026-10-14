package com.example.gasolineras.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.diferenciaPorDiaSemana
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock

/** Por debajo de esto (0,3 cent/L) el dia de la semana no importa. */
private const val DIFERENCIA_RELEVANTE = 0.003

private val NOMBRES = mapOf(
    DayOfWeek.MONDAY to "lunes", DayOfWeek.TUESDAY to "martes", DayOfWeek.WEDNESDAY to "miércoles",
    DayOfWeek.THURSDAY to "jueves", DayOfWeek.FRIDAY to "viernes", DayOfWeek.SATURDAY to "sábado",
    DayOfWeek.SUNDAY to "domingo"
)
private val INICIALES = mapOf(
    DayOfWeek.MONDAY to "L", DayOfWeek.TUESDAY to "M", DayOfWeek.WEDNESDAY to "X", DayOfWeek.THURSDAY to "J",
    DayOfWeek.FRIDAY to "V", DayOfWeek.SATURDAY to "S", DayOfWeek.SUNDAY to "D"
)

private sealed interface EstadoMejorDia {
    data object Inicial : EstadoMejorDia
    data object Cargando : EstadoMejorDia
    data object Error : EstadoMejorDia
    data class Datos(val porDia: Map<DayOfWeek, Double>) : EstadoMejorDia
}

/**
 * Bajo demanda: son 28 peticiones pequenas (una por dia), asi que no se lanzan al abrir la ficha.
 * Compara cada dia con la media de su propia semana, para que una subida general no lo enturbie.
 */
@Composable
internal fun MejorDia(gasolinera: Gasolinera, combustible: Combustible, historico: HistoricoRepository) {
    var estado by remember(gasolinera.id, combustible) { mutableStateOf<EstadoMejorDia>(EstadoMejorDia.Inicial) }
    var peticiones by remember(gasolinera.id, combustible) { mutableIntStateOf(0) }
    LaunchedEffect(gasolinera.id, combustible, peticiones) {
        if (peticiones == 0) return@LaunchedEffect
        estado = EstadoMejorDia.Cargando
        val hoy = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        estado = runCatching { historico.diario(gasolinera, combustible, hoy) }.fold(
            onSuccess = { puntos -> EstadoMejorDia.Datos(diferenciaPorDiaSemana(puntos.map { it.fecha to it.precio })) },
            onFailure = { EstadoMejorDia.Error }
        )
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "¿Qué día es más barato?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            when (val e = estado) {
                EstadoMejorDia.Inicial -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Analiza las 4 últimas semanas de ${combustible.etiqueta} aquí.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { peticiones++ }) { Text("Calcular") }
                }
                EstadoMejorDia.Cargando -> Box(Modifier.fillMaxWidth().height(72.dp), Alignment.Center) {
                    LoadingIndicator(Modifier.size(48.dp))
                }
                EstadoMejorDia.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "No se pudo descargar el histórico.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { peticiones++ }) { Text("Reintentar") }
                }
                is EstadoMejorDia.Datos -> ResultadoMejorDia(e.porDia)
            }
        }
    }
}

@Composable
private fun ResultadoMejorDia(porDia: Map<DayOfWeek, Double>) {
    val mejor = porDia.minByOrNull { it.value }
    val peor = porDia.maxByOrNull { it.value }
    if (mejor == null || peor == null || porDia.size < 7) {
        Text(
            "No hay datos suficientes de las últimas semanas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    if (peor.value - mejor.value < DIFERENCIA_RELEVANTE) {
        Text(
            "Aquí el precio apenas cambia según el día: reposta cuando te venga bien.",
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    Text(
        "Suele estar más barata el ${NOMBRES.getValue(mejor.key)}: " +
            "${formatearDecimal(-mejor.value * 100, 1)} cént./L por debajo de la media de su semana. " +
            "El más caro, el ${NOMBRES.getValue(peor.key)}.",
        style = MaterialTheme.typography.bodyMedium
    )
    // Barras centradas en la media: hacia abajo lo barato, hacia arriba lo caro.
    val p = LocalColoresPrecio.current
    val maximo = porDia.values.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
    Row(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = DayOfWeek.entries.joinToString(", ") { d ->
                    val v = porDia[d] ?: 0.0
                    "${NOMBRES.getValue(d)} ${if (v <= 0) "menos" else "más"} ${formatearDecimal(abs(v) * 100, 1)} céntimos"
                }
            },
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        DayOfWeek.entries.forEach { d ->
            val v = porDia[d] ?: 0.0
            val alto = (abs(v) / maximo * 28).dp
            val color = when (d) {
                mejor.key -> p.barato
                peor.key -> p.caro
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(30.dp), contentAlignment = Alignment.BottomCenter) {
                    if (v > 0) Barra(alto, color)
                }
                Box(Modifier.width(20.dp).height(1.dp).background(MaterialTheme.colorScheme.outline))
                Box(Modifier.height(30.dp), contentAlignment = Alignment.TopCenter) {
                    if (v <= 0) Barra(alto, color)
                }
                Text(
                    INICIALES.getValue(d),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (d == mejor.key) FontWeight.Black else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun Barra(alto: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .width(14.dp)
            .height(alto.coerceAtLeast(2.dp))
            .background(color, RoundedCornerShape(4.dp))
    )
}
