package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.ui.components.FuelChip
import com.example.gasolineras.core.ui.components.SwitchRow
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.editor_bifuel_base_fuel
import com.example.gasolineras.resources.editor_bifuel_description
import com.example.gasolineras.resources.editor_bifuel_title
import com.example.gasolineras.resources.editor_consumption_value
import com.example.gasolineras.resources.editor_lpg_consumption_title
import com.example.gasolineras.resources.editor_lpg_range_dual
import com.example.gasolineras.resources.editor_lpg_range_gasoline
import com.example.gasolineras.resources.editor_lpg_tank_title
import com.example.gasolineras.resources.editor_percent_value
import com.example.gasolineras.resources.editor_substitution_title
import com.example.gasolineras.resources.editor_tank_value
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val LPG_STEP = 5
private const val PERCENT = 100

/** The LPG switch and, when it is on, the base fuel and the LPG tank and consumption. */
@Composable
fun BifuelSection(vehicle: Vehicle, onChange: (Vehicle) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SwitchRow(
            title = stringResource(Res.string.editor_bifuel_title),
            description = stringResource(Res.string.editor_bifuel_description),
            active = vehicle.bifuelLpg,
            onChange = { onChange(vehicle.copy(bifuelLpg = it)) }
        )
        if (vehicle.bifuelLpg) BifuelDetails(vehicle, onChange)
    }
}

@Composable
private fun BifuelDetails(vehicle: Vehicle, onChange: (Vehicle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.editor_bifuel_base_fuel), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
            Vehicle.BASE_LPG_FUELS.forEach { fuel ->
                FuelChip(
                    text = fuel.label,
                    selectedItem = vehicle.baseFuel == fuel,
                    overMap = false,
                    followWhenMarked = false,
                    onClick = { if (vehicle.baseFuel != fuel) onChange(vehicle.withBaseFuel(fuel)) }
                )
            }
        }
        val tank = Vehicle.LPG_TANK_RANGE
        SliderRow(
            title = stringResource(Res.string.editor_lpg_tank_title),
            value = stringResource(Res.string.editor_tank_value, vehicle.lpgTankLiters),
            position = vehicle.lpgTankLiters.toFloat(),
            range = tank.first.toFloat()..tank.last.toFloat(),
            steps = (tank.last - tank.first) / LPG_STEP - 1,
            onChange = { onChange(vehicle.copy(lpgTankLiters = (it / LPG_STEP).roundToInt() * LPG_STEP)) }
        )
        if (vehicle.isDualFuelDiesel) DieselSubstitution(vehicle, onChange) else LpgConsumption(vehicle, onChange)
        Text(
            text = lpgRangeNote(vehicle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A single value: how much diesel LPG replaces. The LPG burned is derived from it by energy. */
@Composable
private fun DieselSubstitution(vehicle: Vehicle, onChange: (Vehicle) -> Unit) {
    val range = Vehicle.SUBSTITUTION_RANGE
    val percentage = (vehicle.dieselSubstitution * PERCENT).roundToInt()
    SliderRow(
        title = stringResource(Res.string.editor_substitution_title),
        value = stringResource(Res.string.editor_percent_value, percentage),
        position = percentage.toFloat(),
        range = (range.start * PERCENT).toFloat()..(range.endInclusive * PERCENT).toFloat(),
        steps = ((range.endInclusive - range.start) * PERCENT / LPG_STEP).roundToInt() - 1,
        onChange = { onChange(vehicle.copy(dieselSubstitution = (it / LPG_STEP).roundToInt() * LPG_STEP / 100.0)) }
    )
}

@Composable
private fun LpgConsumption(vehicle: Vehicle, onChange: (Vehicle) -> Unit) {
    val consumption = Vehicle.LPG_CONSUMPTION_RANGE
    SliderRow(
        title = stringResource(Res.string.editor_lpg_consumption_title),
        value = stringResource(Res.string.editor_consumption_value, formatDecimal(vehicle.lpgConsumptionL100, 1)),
        position = vehicle.lpgConsumptionL100.toFloat(),
        range = consumption.start.toFloat()..consumption.endInclusive.toFloat(),
        steps = ((consumption.endInclusive - consumption.start) * 2).toInt() - 1,
        onChange = { onChange(vehicle.copy(lpgConsumptionL100 = (it * 2).roundToInt() / 2.0)) }
    )
}

@Composable
private fun lpgRangeNote(vehicle: Vehicle): String {
    val rangeKm = vehicle.lpgRangeKm.roundToInt()
    return if (vehicle.isDualFuelDiesel) {
        stringResource(
            Res.string.editor_lpg_range_dual,
            rangeKm,
            formatDecimal(vehicle.baseInLpgModeL100, 1),
            formatDecimal(vehicle.lpgL100, 1)
        )
    } else {
        stringResource(Res.string.editor_lpg_range_gasoline, rangeKm)
    }
}
