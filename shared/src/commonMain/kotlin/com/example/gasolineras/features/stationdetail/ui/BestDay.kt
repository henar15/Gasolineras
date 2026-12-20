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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.differenceByWeekday
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.itemOrBlank
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.measure
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_retry
import com.example.gasolineras.resources.bestday_day_above
import com.example.gasolineras.resources.bestday_day_below
import com.example.gasolineras.resources.bestday_error
import com.example.gasolineras.resources.bestday_flat
import com.example.gasolineras.resources.bestday_loading
import com.example.gasolineras.resources.bestday_no_data
import com.example.gasolineras.resources.bestday_summary
import com.example.gasolineras.resources.bestday_title
import com.example.gasolineras.resources.weekday_initials
import com.example.gasolineras.resources.weekday_names
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Below this (0.3 cent per unit) the day of the week does not matter. */
private const val RELEVANT_DIFFERENCE = 0.003

/**
 * Computed only when the section enters the screen: it is 28 small requests (one per day) and the detail is a
 * scrolling Column, so composing it is not enough to know it will be seen.
 */
@Composable
internal fun BestDay(state: BestDayState, fuel: FuelType, onShow: () -> Unit, onRetry: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    val currentOnShown by rememberUpdatedState(onShow)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        // boundsInWindow clips with the parents: outside the visible scroll the height is 0.
        modifier = Modifier.onGloballyPositioned {
            if (state is BestDayState.Initial && it.boundsInWindow().height > 0f) currentOnShown()
        }
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.bestday_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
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
                                stringResource(Res.string.bestday_error),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
                        }
                        is BestDayState.Data -> BestDayResult(e.byDay, fuel)
                    }
                }
            }
        }
    }
}

/** Same shape as [BestDayResult]: two lines of text and the seven bars with their initial. */
@Composable
private fun BestDaySkeleton() {
    val initials = stringArrayResource(Res.array.weekday_initials)
    val loadingDescription = stringResource(Res.string.bestday_loading)
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    val height = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.lineHeight.toDp() }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = loadingDescription }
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
                        initials.itemOrBlank(d.ordinal),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BestDayResult(byDay: Map<DayOfWeek, Double>, fuel: FuelType) {
    val names = stringArrayResource(Res.array.weekday_names)
    val initials = stringArrayResource(Res.array.weekday_initials)
    val best = byDay.minByOrNull { it.value }
    val worst = byDay.maxByOrNull { it.value }
    if (best == null || worst == null || byDay.size < 7) {
        Text(
            stringResource(Res.string.bestday_no_data),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    if (worst.value - best.value < RELEVANT_DIFFERENCE) {
        Text(
            stringResource(Res.string.bestday_flat),
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    Text(
        stringResource(
            Res.string.bestday_summary,
            names.itemOrBlank(best.key.ordinal),
            formatDecimal(-best.value * 100, 1),
            names.itemOrBlank(worst.key.ordinal),
            fuel.priceUnit.measure
        ),
        style = MaterialTheme.typography.bodyMedium
    )
    // What TalkBack says: one phrase per day ("lunes menos 1,2 céntimos").
    val spoken = DayOfWeek.entries.map { d ->
        val v = byDay[d] ?: 0.0
        stringResource(
            if (v <= 0) Res.string.bestday_day_below else Res.string.bestday_day_above,
            names.itemOrBlank(d.ordinal),
            formatDecimal(abs(v) * 100, 1)
        )
    }.joinToString(", ")
    // Bars centered on the average: cheap downwards, expensive upwards.
    val p = LocalPriceColors.current
    val maximum = byDay.values.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
    Row(
        Modifier
            .fillMaxWidth()
            // A-18: as an image, so the web accessibility layer exposes the spoken summary.
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Image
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
                    initials.itemOrBlank(d.ordinal),
                    style = if (d == best.key) {
                        MaterialTheme.typography.labelMediumEmphasized
                    } else {
                        MaterialTheme.typography.labelMedium
                    }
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
