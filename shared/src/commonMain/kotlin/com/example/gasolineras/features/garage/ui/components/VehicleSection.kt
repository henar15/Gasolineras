package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.editor_consumption_base_title
import com.example.gasolineras.resources.editor_consumption_title
import com.example.gasolineras.resources.editor_consumption_value
import com.example.gasolineras.resources.editor_tank_title
import com.example.gasolineras.resources.editor_tank_value
import com.example.gasolineras.resources.editor_vehicle_note
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val TANK_STEP_LITERS = 5
private const val CONSUMPTION_STEPS_PER_LITER = 2

private fun halfLiters(position: Float): Double =
    (position * CONSUMPTION_STEPS_PER_LITER).roundToInt() / CONSUMPTION_STEPS_PER_LITER.toDouble()

/** Tank and consumption. Used for the savings per tank and the "Best" order. */
@Composable
fun VehicleSection(vehicle: Vehicle, onChange: (Vehicle) -> Unit, modifier: Modifier = Modifier) {
    val texts = LocalFormatTexts.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.tight)) {
        Text(
            text = stringResource(Res.string.editor_vehicle_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val tank = Vehicle.TANK_RANGE
        SliderRow(
            title = stringResource(Res.string.editor_tank_title),
            value = stringResource(Res.string.editor_tank_value, vehicle.tankLiters),
            position = vehicle.tankLiters.toFloat(),
            range = tank.first.toFloat()..tank.last.toFloat(),
            steps = (tank.last - tank.first) / TANK_STEP_LITERS - 1,
            onChange = { onChange(vehicle.copy(tankLiters = it.roundToInt())) }
        )
        val consumption = Vehicle.CONSUMPTION_RANGE
        SliderRow(
            title = if (vehicle.bifuelLpg) {
                stringResource(Res.string.editor_consumption_base_title, texts.fuelPhrase(vehicle.baseFuel))
            } else {
                stringResource(Res.string.editor_consumption_title)
            },
            value = stringResource(Res.string.editor_consumption_value, formatDecimal(vehicle.consumptionL100, 1)),
            position = vehicle.consumptionL100.toFloat(),
            range = consumption.start.toFloat()..consumption.endInclusive.toFloat(),
            steps = ((consumption.endInclusive - consumption.start) * CONSUMPTION_STEPS_PER_LITER).toInt() - 1,
            onChange = { onChange(vehicle.copy(consumptionL100 = halfLiters(it))) }
        )
    }
}
