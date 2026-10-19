package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.differenceByWeekday
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock

/** Below this (0.3 cent/L) the day of the week does not matter. */
private const val RELEVANT_DIFFERENCE = 0.003

private val NAMES = mapOf(
    DayOfWeek.MONDAY to "lunes", DayOfWeek.TUESDAY to "martes", DayOfWeek.WEDNESDAY to "miércoles",
    DayOfWeek.THURSDAY to "jueves", DayOfWeek.FRIDAY to "viernes", DayOfWeek.SATURDAY to "sábado",
    DayOfWeek.SUNDAY to "domingo"
)
private val INITIALS = mapOf(
    DayOfWeek.MONDAY to "L", DayOfWeek.TUESDAY to "M", DayOfWeek.WEDNESDAY to "X", DayOfWeek.THURSDAY to "J",
    DayOfWeek.FRIDAY to "V", DayOfWeek.SATURDAY to "S", DayOfWeek.SUNDAY to "D"
)

private sealed interface BestDayState {
    /** The section has not been seen yet: the skeleton is painted, but nothing is requested. */
    data object Initial : BestDayState
    data object Loading : BestDayState
    data object Error : BestDayState
    data class Data(val byDay: Map<DayOfWeek, Double>) : BestDayState
}

/**
 * Computed only when the section enters the screen: it is 28 small requests (one per day) and the detail is a
 * scrolling Column, so composing it is not enough to know it will be seen. Compares each day with the average of its
 * own week, so a general rise does not blur it.
 */
@Composable
internal fun BestDay(station: Station, fuel: FuelType, history: HistoryRepository) {
    val clock = LocalClock.current
    var state by remember(station.id, fuel) { mutableStateOf<BestDayState>(BestDayState.Initial) }
    var retries by remember(station.id, fuel) { mutableIntStateOf(0) }
    // One-way: once seen, changing the fuel recomputes even if the section does not move (if it were reset,
    // onGloballyPositioned might not be called again and the skeleton would stay).
    var view by remember(station.id) { mutableStateOf(false) }
    LaunchedEffect(station.id, fuel, retries, view) {
        if (!view) return@LaunchedEffect
        state = BestDayState.Loading
        val today = clock.localNow().date
        state = runSuspendCatching { history.daily(station, fuel, today) }.fold(
            onSuccess = { points -> BestDayState.Data(differenceByWeekday(points.map { it.date to it.price })) },
            onFailure = { BestDayState.Error }
        )
    }

    val motion = MaterialTheme.motionScheme
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        // boundsInWindow clips with the parents: outside the visible scroll the height is 0.
        modifier = Modifier.onGloballyPositioned { if (!view && it.boundsInWindow().height > 0f) view = true }
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "¿Qué día es más barato?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            AnimatedContent(
                targetState = state,
                // Initial and Loading are the same skeleton: going from one to the other crosses nothing.
                contentKey = { if (it is BestDayState.Initial) BestDayState.Loading else it },
                transitionSpec = {
                    (fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()))
                        .using(SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() })
                }
            ) { e ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (e) {
                        BestDayState.Initial, BestDayState.Loading -> BestDaySkeleton()
                        BestDayState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "No se pudo descargar el histórico.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { retries++ }) { Text("Reintentar") }
                        }
                        is BestDayState.Data -> BestDayResult(e.byDay)
                    }
                }
            }
        }
    }
}

/** Same shape as [BestDayResult]: two lines of text and the seven bars with their initial. */
@Composable
private fun BestDaySkeleton() {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    val height = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.lineHeight.toDp() }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = "Calculando el día más barato" }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1f, 0.9f, 0.55f).forEach { width ->
                Box(Modifier.height(height).fillMaxWidth(width).padding(vertical = 3.dp).background(bone, RoundedCornerShape(4.dp)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            DayOfWeek.entries.forEach { d ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(30.dp))
                    Box(Modifier.width(20.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    Box(Modifier.height(30.dp), contentAlignment = Alignment.TopCenter) { Bar(10.dp, bone) }
                    Text(
                        INITIALS.getValue(d),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BestDayResult(byDay: Map<DayOfWeek, Double>) {
    val best = byDay.minByOrNull { it.value }
    val worst = byDay.maxByOrNull { it.value }
    if (best == null || worst == null || byDay.size < 7) {
        Text(
            "No hay datos suficientes de las últimas semanas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    if (worst.value - best.value < RELEVANT_DIFFERENCE) {
        Text(
            "Aquí el precio apenas cambia según el día: reposta cuando te venga bien.",
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    Text(
        "Suele estar más barata el ${NAMES.getValue(best.key)}: " +
            "${formatDecimal(-best.value * 100, 1)} cént./L por debajo de la media de su semana. " +
            "El más caro, el ${NAMES.getValue(worst.key)}.",
        style = MaterialTheme.typography.bodyMedium
    )
    // Bars centered on the average: cheap downwards, expensive upwards.
    val p = LocalPriceColors.current
    val maximum = byDay.values.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
    Row(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = DayOfWeek.entries.joinToString(", ") { d ->
                    val v = byDay[d] ?: 0.0
                    "${NAMES.getValue(d)} ${if (v <= 0) "menos" else "más"} ${formatDecimal(abs(v) * 100, 1)} céntimos"
                }
            },
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        DayOfWeek.entries.forEach { d ->
            val v = byDay[d] ?: 0.0
            val height = (abs(v) / maximum * 28).dp
            val color = when (d) {
                best.key -> p.cheap
                worst.key -> p.expensive
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(30.dp), contentAlignment = Alignment.BottomCenter) {
                    if (v > 0) Bar(height, color)
                }
                Box(Modifier.width(20.dp).height(1.dp).background(MaterialTheme.colorScheme.outline))
                Box(Modifier.height(30.dp), contentAlignment = Alignment.TopCenter) {
                    if (v <= 0) Bar(height, color)
                }
                Text(
                    INITIALS.getValue(d),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (d == best.key) FontWeight.Black else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun Bar(height: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .width(14.dp)
            .height(height.coerceAtLeast(2.dp))
            .background(color, RoundedCornerShape(4.dp))
    )
}
