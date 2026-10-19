package com.example.gasolineras.features.garage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.platform.HandleBack
import com.example.gasolineras.core.theme.components.ConnectedButtons
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.FuelChip
import com.example.gasolineras.core.ui.components.labelOf
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.explore.ui.FuelRow
import com.example.gasolineras.features.explore.ui.RADII_KM
import com.example.gasolineras.features.settings.ui.SwitchRow
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/** The draft survives rotation and the system killing the activity (VehicleProfile is serializable). */
private val ProfileSaver: Saver<VehicleProfile, String> = Saver(
    save = { Json.encodeToString(VehicleProfile.serializer(), it) },
    restore = { Json.decodeFromString(VehicleProfile.serializer(), it) }
)

/**
 * Edits a profile (car + what Explore starts with) or creates one if [profile] is null. Nothing is saved until "Save"
 * is tapped; leaving with changes asks for confirmation.
 */
@Composable
fun ProfileEditorScreen(
    profile: VehicleProfile?,
    initialBifuel: Boolean = false,
    canDelete: Boolean,
    onSave: (VehicleProfile) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    val haptics = rememberHaptics()
    val original = remember { profile ?: initialProfile(Vehicle(), "").copy(name = "") }
    var draft by rememberSaveable(stateSaver = ProfileSaver) { mutableStateOf(
            if (initialBifuel) original.copy(vehicle = original.vehicle.copy(bifuelLpg = true)) else original
        )
    }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val hasChanges = draft != original
    val validName = draft.name.isNotBlank()
    // Save, delete and exit are handled only once: a quick double tap would create two profiles and call popBackStack
    // twice (also popping the screen underneath).
    var done by remember { mutableStateOf(false) }
    fun once(action: () -> Unit) {
        if (done) return
        done = true
        action()
    }
    val exit = { if (hasChanges) confirmDiscard = true else once(onBack) }
    HandleBack(active = hasChanges) { confirmDiscard = true }

    ToolScreen(
        title = if (profile == null) "Nuevo coche" else "Editar coche",
        onBack = exit,
        actions = {
            TextButton(
                enabled = validName,
                onClick = {
                    once {
                        haptics.confirm()
                        onSave(draft.copy(name = draft.name.trim()))
                        onBack()
                    }
                }
            ) { Text("Guardar") }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it.take(MAX_PROFILE_NAME_LENGTH)) },
                label = { Text("Nombre") },
                placeholder = { Text("Por ejemplo, Furgo") },
                singleLine = true,
                isError = !validName,
                supportingText = {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            if (validName) "" else "Ponle un nombre para guardarlo",
                            modifier = Modifier.weight(1f)
                        )
                        Text("${draft.name.length}/$MAX_PROFILE_NAME_LENGTH")
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Section("Tipo") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.selectableGroup()
                ) {
                    VehicleType.entries.forEach { type ->
                        FuelChip(
                            text = labelOf(type),
                            selectedItem = draft.type == type,
                            overMap = false,
                            followWhenMarked = false,
                            onClick = {
                                if (draft.type != type) {
                                    haptics.selection()
                                    draft = draft.copy(type = type)
                                }
                            }
                        )
                    }
                }
            }

            Section("Combustible habitual") {
                FuelRow(
                    selectedItem = draft.search.fuel,
                    overMap = false,
                    onChange = {
                        haptics.selection()
                        draft = draft.copy(search = draft.search.copy(fuel = it))
                    }
                )
            }

            VehicleSection(
                vehicle = draft.vehicle,
                onChange = { fresh ->
                    if (fresh != draft.vehicle) haptics.step()
                    draft = draft.copy(vehicle = fresh)
                }
            )

            BifuelSection(
                vehicle = draft.vehicle,
                onChange = { fresh ->
                    if (fresh != draft.vehicle) haptics.step()
                    draft = draft.copy(vehicle = fresh)
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Al abrir la app", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Section("Orden") {
                    ConnectedButtons(
                        options = SortOrder.entries,
                        selected = draft.search.sortOrder,
                        label = { it.label },
                        onSelection = { sortOrder ->
                            if (draft.search.sortOrder != sortOrder) {
                                haptics.selection()
                                draft = draft.copy(search = draft.search.copy(sortOrder = sortOrder))
                            }
                        }
                    )
                }
                Section("Distancia máxima") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.selectableGroup()
                    ) {
                        RADII_KM.forEach { radius ->
                            FuelChip(
                                text = if (radius == null) "Todas" else "$radius km",
                                selectedItem = draft.search.radiusKm == radius,
                                overMap = false,
                                followWhenMarked = false,
                                onClick = {
                                    if (draft.search.radiusKm != radius) {
                                        haptics.selection()
                                        draft = draft.copy(search = draft.search.copy(radiusKm = radius))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (profile != null) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        enabled = canDelete,
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Borrar este coche") }
                    if (!canDelete) {
                        Text(
                            "Es tu único coche: siempre tiene que quedar uno.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("¿Descartar cambios?") },
            text = { Text("Lo que has cambiado en este coche no se guardará.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    once(onBack)
                }) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text("Seguir editando") }
            }
        )
    }

    if (confirmDelete && profile != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("¿Borrar «${profile.name}»?") },
            text = { Text("Se borran su coche y sus preferencias de búsqueda. No se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        once {
                            haptics.confirm()
                            onDelete()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Borrar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}

/** Tank and consumption. Used for the savings per tank and the "Best" order. */
@Composable
internal fun VehicleSection(vehicle: Vehicle, onChange: (Vehicle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Se usa para calcular el ahorro por depósito y el orden «Mejor».",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val tank = Vehicle.TANK_RANGE
        SliderRow(
            title = "Depósito",
            value = "${vehicle.tankLiters} L",
            position = vehicle.tankLiters.toFloat(),
            range = tank.first.toFloat()..tank.last.toFloat(),
            // Steps of 5 L.
            steps = (tank.last - tank.first) / 5 - 1,
            onChange = { onChange(vehicle.copy(tankLiters = it.roundToInt())) }
        )

        val consumption = Vehicle.CONSUMPTION_RANGE
        SliderRow(
            title = if (vehicle.bifuelLpg) "Consumo solo con ${vehicle.baseFuel.shortName}" else "Consumo",
            value = "${formatDecimal(vehicle.consumptionL100, 1)} L/100 km",
            position = vehicle.consumptionL100.toFloat(),
            range = consumption.start.toFloat()..consumption.endInclusive.toFloat(),
            // Steps of 0.5 L/100 km.
            steps = ((consumption.endInclusive - consumption.start) * 2).toInt() - 1,
            onChange = { onChange(vehicle.copy(consumptionL100 = (it * 2).roundToInt() / 2.0)) }
        )
    }
}

@Composable
internal fun BifuelSection(vehicle: Vehicle, onChange: (Vehicle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SwitchRow(
            title = "Coche bifuel (GLP)",
            description = "Activa la comparativa con GLP y la autonomía con GLP en las rutas. Gasolina bifuel o diésel dual-fuel.",
            active = vehicle.bifuelLpg,
            onChange = { onChange(vehicle.copy(bifuelLpg = it)) }
        )
        if (!vehicle.bifuelLpg) return@Column

        Text("Combustible principal", style = MaterialTheme.typography.bodyLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup()
        ) {
            Vehicle.BASE_LPG_FUELS.forEach { c ->
                FuelChip(
                    text = c.label,
                    selectedItem = vehicle.baseFuel == c,
                    overMap = false,
                    followWhenMarked = false,
                    onClick = { if (vehicle.baseFuel != c) onChange(vehicle.withBaseFuel(c)) }
                )
            }
        }

        val tank = Vehicle.LPG_TANK_RANGE
        SliderRow(
            title = "Depósito de GLP",
            value = "${vehicle.lpgTankLiters} L",
            position = vehicle.lpgTankLiters.toFloat(),
            range = tank.first.toFloat()..tank.last.toFloat(),
            steps = (tank.last - tank.first) / 5 - 1,
            onChange = { onChange(vehicle.copy(lpgTankLiters = (it / 5).roundToInt() * 5)) }
        )

        if (vehicle.isDualFuelDiesel) {
            // A single value: how much diesel LPG replaces. The LPG burned is derived from it by energy.
            val range = Vehicle.SUBSTITUTION_RANGE
            val percentage = (vehicle.dieselSubstitution * 100).roundToInt()
            SliderRow(
                title = "Gasóleo que sustituye el GLP",
                value = "$percentage %",
                position = percentage.toFloat(),
                range = (range.start * 100).toFloat()..(range.endInclusive * 100).toFloat(),
                // Steps of 5 points.
                steps = ((range.endInclusive - range.start) * 100 / 5).roundToInt() - 1,
                onChange = { onChange(vehicle.copy(dieselSubstitution = (it / 5).roundToInt() * 5 / 100.0)) }
            )
        } else {
            val consumption = Vehicle.LPG_CONSUMPTION_RANGE
            SliderRow(
                title = "Consumo solo con GLP",
                value = "${formatDecimal(vehicle.lpgConsumptionL100, 1)} L/100 km",
                position = vehicle.lpgConsumptionL100.toFloat(),
                range = consumption.start.toFloat()..consumption.endInclusive.toFloat(),
                steps = ((consumption.endInclusive - consumption.start) * 2).toInt() - 1,
                onChange = { onChange(vehicle.copy(lpgConsumptionL100 = (it * 2).roundToInt() / 2.0)) }
            )
        }
        Text(
            "Autonomía con GLP: unos ${vehicle.lpgRangeKm.roundToInt()} km " +
                "(el depósito se llena al 80 %). " +
                if (vehicle.isDualFuelDiesel) {
                    "En modo mixto gasta unos ${formatDecimal(vehicle.baseInLpgModeL100, 1)} L de gasóleo " +
                        "y ${formatDecimal(vehicle.lpgL100, 1)} L de GLP cada 100 km (1 L de gasóleo " +
                        "equivale a unos 1,4 L de GLP). Si apuntas repostajes, se usará tu consumo real."
                } else {
                    "El consumo con gasolina es el de arriba."
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: String,
    position: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = position,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            // TalkBack announces "Tank, 50 L" instead of a percentage.
            modifier = Modifier.semantics { stateDescription = value; contentDescription = title }
        )
    }
}
