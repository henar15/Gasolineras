package com.example.gasolineras.features.lpg.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.features.explore.ui.LocationState
import com.example.gasolineras.features.lpg.domain.BifuelComparison
import com.example.gasolineras.features.lpg.domain.BifuelFuel
import com.example.gasolineras.features.lpg.domain.RefuelOption
import com.example.gasolineras.features.lpg.domain.bestOption
import com.example.gasolineras.features.lpg.domain.compareBifuel
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Minor differences (euros per 100 km) are considered a tie. */
private const val TIE_EUROS_100 = 0.10

@Composable
fun LpgScreen(
    viewModel: LpgViewModel,
    location: LocationState,
    vehicle: Vehicle,
    refuels: List<Refuel>,
    onRequestLocation: () -> Unit,
    onEditCar: () -> Unit,
    onActivateBifuel: () -> Unit,
    onPlanRoute: () -> Unit,
    onStationClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val position = (location as? LocationState.Available)?.let { GeoCoordinate(it.latitude, it.longitude) }
    LaunchedEffect(position, vehicle.baseFuel) { viewModel.configure(position, vehicle.baseFuel) }

    ToolScreen(title = "¿GLP o ${vehicle.baseFuel.shortName}?", onBack = onBack) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!vehicle.bifuelLpg) {
                Notice(
                    title = "Configura tu coche con GLP",
                    text = "Para comparar necesito saber si es gasolina bifuel o diésel dual-fuel, cuánto " +
                        "gasta con cada combustible y el tamaño del depósito de GLP."
                ) {
                    Button(onClick = onActivateBifuel) { Text("Configurar coche con GLP") }
                }
                return@Column
            }
            if (position == null) {
                Notice(
                    title = "Necesito tu ubicación",
                    text = "La comparativa usa las gasolineras de ${vehicle.baseFuel.shortName} y de GLP que tienes cerca."
                ) {
                    Button(onClick = onRequestLocation) { Text("Activar ubicación") }
                }
                return@Column
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Buscar a menos de", style = MaterialTheme.typography.labelLarge)
                LPG_RADII_KM.forEach { km ->
                    FilterChip(
                        selected = state.radiusKm == km,
                        onClick = { viewModel.onRadius(km) },
                        label = { Text("$km km") },
                        shape = CircleShape
                    )
                }
            }

            val error = state.error
            when {
                state.loading && state.lpg.isEmpty() && state.primary.isEmpty() ->
                    LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(64.dp))
                error != null -> Notice("No se pudieron descargar los precios", error.asString()) {
                    Button(onClick = viewModel::load) { Text("Reintentar") }
                }
                else -> ComparisonCard(
                    state = state,
                    vehicle = vehicle,
                    refuels = refuels,
                    onEditCar = onEditCar,
                    onPlanRoute = onPlanRoute,
                    onStationClick = onStationClick
                )
            }
        }
    }
}

@Composable
private fun ComparisonCard(
    state: LpgUiState,
    vehicle: Vehicle,
    refuels: List<Refuel>,
    onEditCar: () -> Unit,
    onPlanRoute: () -> Unit,
    onStationClick: (String) -> Unit
) {
    val base = vehicle.baseFuel
    val name = base.shortName
    val dual = vehicle.isDualFuelDiesel
    val realBase = realConsumption(refuels, base)
    val realLpg = realConsumption(refuels, FuelType.LPG)
    var useReal by rememberSaveable { mutableStateOf(true) }
    val real = useReal && (realBase != null || realLpg != null)
    val baseConsumption: Double
    val lpgConsumption: Double
    val baseInLpgMode: Double
    if (dual) {
        // A dual-fuel runs in mixed mode: the diesel and LPG of the refuels are those of the mixed mode. The
        // consumption with diesel only (no LPG) comes from Settings.
        baseConsumption = vehicle.consumptionL100
        lpgConsumption = realLpg?.takeIf { useReal }?.l100 ?: vehicle.lpgL100
        baseInLpgMode = realBase?.takeIf { useReal }?.l100 ?: vehicle.baseInLpgModeL100
    } else {
        baseConsumption = realBase?.takeIf { useReal }?.l100 ?: vehicle.consumptionL100
        lpgConsumption = realLpg?.takeIf { useReal }?.l100 ?: vehicle.lpgL100
        baseInLpgMode = 0.0
    }

    val lpgLiters = vehicle.lpgTankLiters * Vehicle.USABLE_LPG_FILL
    val bestBase = bestOption(state.primary, vehicle.tankLiters.toDouble(), baseConsumption)
    val bestLpg = bestOption(state.lpg, lpgLiters, lpgConsumption)

    if (bestBase == null || bestLpg == null) {
        Notice(
            title = if (bestLpg == null) "No hay GLP a menos de ${state.radiusKm} km" else "No hay $name cerca",
            text = "Prueba con un radio mayor. Hoy, sin una gasolinera de GLP a mano, toca $name."
        ) {}
        return
    }

    var km by rememberSaveable { mutableFloatStateOf(100f) }
    val lpgRange = lpgLiters / lpgConsumption * 100.0
    val c = compareBifuel(
        primaryPrice = bestBase.price,
        primaryConsumption = baseConsumption,
        primaryDistanceKm = bestBase.distanceKm ?: 0.0,
        primaryRangeKm = vehicle.tankLiters / baseConsumption * 100.0,
        lpgPrice = bestLpg.price,
        lpgConsumption = lpgConsumption,
        lpgDistanceKm = bestLpg.distanceKm ?: 0.0,
        lpgRangeKm = lpgRange,
        tripKm = km.toDouble(),
        primaryConsumptionInLpgMode = baseInLpgMode
    )

    Verdict(
        c,
        primaryName = name.replaceFirstChar { it.uppercase() },
        lpgName = if (dual) "Modo mixto (GLP)" else "GLP"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FuelCard(
            title = "Solo ${base.label}",
            best = bestBase,
            nearest = state.primary.firstOrNull(),
            cost100 = c.primaryCost100,
            consumption = "${formatDecimal(baseConsumption, 1)} L/100",
            wins = c.worthIt == BifuelFuel.PRIMARY && abs(c.savings100) >= TIE_EUROS_100,
            onStationClick = onStationClick,
            modifier = Modifier.weight(1f)
        )
        FuelCard(
            title = if (dual) "Mixto GLP + diésel" else "GLP",
            best = bestLpg,
            nearest = state.lpg.firstOrNull(),
            cost100 = c.lpgCost100,
            consumption = if (dual) {
                "${formatDecimal(lpgConsumption, 1)} L GLP + ${formatDecimal(baseInLpgMode, 1)} L gasóleo"
            } else {
                "${formatDecimal(lpgConsumption, 1)} L/100"
            },
            wins = c.worthIt == BifuelFuel.LPG && abs(c.savings100) >= TIE_EUROS_100,
            onStationClick = onStationClick,
            modifier = Modifier.weight(1f)
        )
    }

    // Trip of X km.
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Un trayecto de",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Text("${km.roundToInt()} km", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            }
            Slider(
                value = km,
                onValueChange = { km = (it / 10).roundToInt() * 10f },
                valueRange = 10f..1000f,
                modifier = Modifier.semantics {
                    contentDescription = "Kilómetros del trayecto"
                    stateDescription = "${km.roundToInt()} km"
                }
            )
            CostRow("Solo con $name", c.primaryTripCost)
            CostRow(if (dual) "En modo mixto (GLP)" else "Con GLP", c.lpgTripCost)
            Text(
                when {
                    abs(c.tripSavings) < 0.05 -> "Prácticamente lo mismo."
                    c.tripSavings > 0 -> "Con GLP ahorras ${euros(c.tripSavings)}."
                    else -> "Solo con $name ahorras ${euros(-c.tripSavings)}."
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
            if (km > lpgRange * 0.9) {
                val stops = ceil(km / (lpgRange * 0.9)).toInt() - 1
                Text(
                    "Tu GLP da para unos ${lpgRange.roundToInt()} km: en este viaje tendrás que repostar GLP " +
                        "${if (stops <= 1) "una vez" else "$stops veces"} por el camino, y en ruta escasea.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(onClick = onPlanRoute) { Text("Ver las GLP de mi ruta") }
            }
        }
    }

    // Consumptions and limit price.
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (c.lpgPriceLimit > 0) {
                    "El GLP compensa mientras cueste menos de ${formatPrice(c.lpgPriceLimit)} " +
                        "(con el $name a ${formatPrice(bestBase.price)})."
                } else {
                    "Con estos consumos el modo mixto no ahorra gasóleo: revisa los datos del coche."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            val lpgModeConsumption = if (dual) {
                "${formatDecimal(lpgConsumption, 1)} L de GLP + ${formatDecimal(baseInLpgMode, 1)} L de gasóleo"
            } else {
                "${formatDecimal(lpgConsumption, 1)} L/100 km"
            }
            val origin = if (real) "de tus repostajes" else "de Ajustes"
            Text(
                "Consumos ($origin): ${formatDecimal(baseConsumption, 1)} L/100 km solo con $name; " +
                    "en modo GLP, $lpgModeConsumption.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (realBase != null || realLpg != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Usar el consumo real de mis repostajes",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = useReal, onCheckedChange = { useReal = it })
                }
            }
            TextButton(onClick = onEditCar) { Text("Editar datos del coche") }
            Text(
                if (dual) {
                    "En un diésel dual-fuel el GLP se inyecta junto al gasóleo y sustituye solo una parte, " +
                        "así que el modo GLP siempre gasta algo de gasóleo. "
                } else {
                    "Los bifuel arrancan con gasolina y pasan a GLP al calentarse: en trayectos muy cortos gastas " +
                        "algo de gasolina igualmente. "
                } + "El desvío hasta cada gasolinera (ida y vuelta) se reparte entre lo que dura el depósito.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Verdict(c: BifuelComparison, primaryName: String, lpgName: String) {
    val p = LocalPriceColors.current
    val tie = abs(c.savings100) < TIE_EUROS_100
    val (background, text) = if (tie) {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        p.cheapContainer to p.onCheapContainer
    }
    Surface(color = background, contentColor = text, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Hoy te conviene", style = MaterialTheme.typography.labelLarge)
            Text(
                when {
                    tie -> "Da igual"
                    c.worthIt == BifuelFuel.LPG -> lpgName
                    else -> primaryName
                },
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                if (tie) {
                    "Cuesta prácticamente lo mismo cada 100 km."
                } else {
                    "Ahorras ${euros(abs(c.savings100))} cada 100 km " +
                        "(${(abs(c.relativeSavings) * 100).roundToInt()} % menos)."
                },
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun FuelCard(
    title: String,
    best: RefuelOption,
    nearest: RefuelOption?,
    cost100: Double,
    consumption: String,
    wins: Boolean,
    onStationClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPriceColors.current
    Surface(
        color = if (wins) p.cheapContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (wins) p.onCheapContainer else MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(euros(cost100), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Text("cada 100 km", style = MaterialTheme.typography.labelSmall)
            Text(
                "${formatPrice(best.price)} · $consumption",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Mejor opción: ${best.station.brandLabel.ifBlank { "Gasolinera" }}" +
                    (best.distanceKm?.let { " a ${formatDistance(it)}" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onStationClick(best.station.id) }
            )
            if (nearest != null && nearest.station.id != best.station.id) {
                Text(
                    "Más cercana: ${nearest.station.brandLabel.ifBlank { "Gasolinera" }}" +
                        (nearest.distanceKm?.let { " a ${formatDistance(it)}" } ?: "") +
                        " (${formatDecimal(nearest.price, 3)})",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clickable { onStationClick(nearest.station.id) }
                )
            }
        }
    }
}

@Composable
private fun CostRow(label: String, euros: Double) {
    Row {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(euros(euros), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Notice(title: String, text: String, actions: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text, style = MaterialTheme.typography.bodyMedium)
            actions()
        }
    }
}

private fun euros(value: Double): String = formatDecimal(value, 2) + " €"
