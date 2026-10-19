package com.example.gasolineras.features.route.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.platform.MapPoint
import com.example.gasolineras.core.platform.StationsMap
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.FuelChip
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.ui.components.PricePill
import com.example.gasolineras.core.ui.components.priceLevel
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.explore.ui.FuelRow
import com.example.gasolineras.features.explore.ui.LocationState
import com.example.gasolineras.features.route.domain.LegWithoutStation
import com.example.gasolineras.features.route.domain.RouteStation
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Clock

/** A warning is shown if a leg without stations eats more than this of the range (reserve margin). */
private const val SAFE_RANGE_FRACTION = 0.8

@Composable
fun RouteScreen(
    viewModel: RouteViewModel,
    location: LocationState,
    vehicle: Vehicle,
    onStationClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val position = location as? LocationState.Available
    LaunchedEffect(position) { viewModel.onLocation(position?.let { GeoCoordinate(it.latitude, it.longitude) }) }

    val haptics = rememberHaptics()

    ToolScreen(title = "Gasolineras en mi ruta", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlaceField(
                    label = "Desde",
                    text = state.originText,
                    empty = if (position != null) "Tu ubicación" else "Elige el origen",
                    // Origin null = leave from the location: said with the icon, not only with text.
                    emptyIcon = if (position != null && state.origin == null) AppIcons.MyLocation else null,
                    onText = { viewModel.onText(Endpoint.ORIGIN, it) },
                    onFocus = { viewModel.onEdit(Endpoint.ORIGIN) },
                    onDelete = { viewModel.onPick(Endpoint.ORIGIN, null) }
                )
                PlaceField(
                    label = "Hasta",
                    text = state.destinationText,
                    empty = "Ciudad, pueblo o dirección",
                    onText = { viewModel.onText(Endpoint.DESTINATION, it) },
                    onFocus = { viewModel.onEdit(Endpoint.DESTINATION) },
                    onDelete = { viewModel.onText(Endpoint.DESTINATION, "") }
                )
            }

            val editing = state.editing
            if (editing != null && (state.suggestions.isNotEmpty() || state.searching || editing == Endpoint.ORIGIN)) {
                Suggestions(
                    suggestions = state.suggestions,
                    searching = state.searching,
                    offerLocation = editing == Endpoint.ORIGIN && position != null,
                    onPick = { viewModel.onPick(editing, it) }
                )
                return@Column
            }

            Spacer(Modifier.height(8.dp))
            FuelRow(
                selectedItem = state.fuel,
                onChange = {
                    haptics.selection()
                    viewModel.onFuel(it)
                },
                overMap = false,
                margin = 16.dp
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("A menos de", style = MaterialTheme.typography.labelLarge)
                DETOURS_KM.forEach { km ->
                    FuelChip(
                        text = "${km.roundToInt()} km",
                        selectedItem = state.detourKm == km,
                        onClick = {
                            if (state.detourKm != km) {
                                haptics.selection()
                                viewModel.onDetour(km)
                            }
                        },
                        overMap = false
                    )
                }
            }

            val route = state.route
            val error = state.error
            when {
                state.computing -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    LoadingIndicator(Modifier.size(64.dp))
                    Text("Calculando la ruta y buscando gasolineras…", style = MaterialTheme.typography.bodyLarge)
                }
                error != null -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    Text(error.asString(), style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = viewModel::compute) { Text("Reintentar") }
                }
                route == null -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    Icon(
                        AppIcons.Directions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        "Planifica tu ruta",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Elige el destino y te enseño las gasolineras del combustible que eches a lo largo del " +
                            "camino, dónde está la más barata y los tramos sin ninguna (útil con GLP).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                else -> RouteResult(state, position, vehicle, onStationClick)
            }
        }
    }
}

@Composable
private fun PlaceField(
    label: String,
    text: String,
    empty: String,
    emptyIcon: ImageVector? = null,
    onText: (String) -> Unit,
    onFocus: () -> Unit,
    onDelete: () -> Unit
) {
    // With TextFieldState so the label can stay always on top (alwaysMinimize): that way the help text («Tu
    // ubicación») shows without focus. The ViewModel still rules: if the text changes from outside (choosing a
    // suggestion, clearing) it is copied here; what is typed is sent to it. The sent values with no echo yet: when
    // coming back from the ViewModel they must not overwrite what was typed later (with fast typing the echo of "Tol"
    // arrives when the field already says "Tole").
    val state = rememberTextFieldState(text)
    val sent = remember { ArrayDeque<String>() }
    // What the ViewModel put (or the initial value): it is not sent back as if it had been typed.
    val outerRing = remember { arrayOf<String?>(text) }
    val onType by rememberUpdatedState(onText)
    LaunchedEffect(text) {
        val eco = sent.indexOf(text)
        if (eco >= 0) {
            repeat(eco + 1) { sent.removeFirst() }
        } else if (state.text.toString() != text) {
            sent.clear()
            outerRing[0] = text
            state.setTextAndPlaceCursorAtEnd(text)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect {
            if (it == outerRing[0]) {
                outerRing[0] = null
            } else {
                outerRing[0] = null
                sent.addLast(it)
                onType(it)
            }
        }
    }
    OutlinedTextField(
        state = state,
        label = { Text(label) },
        labelPosition = TextFieldLabelPosition.Attached(alwaysMinimize = true),
        placeholder = { Text(empty, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = if (emptyIcon != null && text.isEmpty()) {
            { Icon(emptyIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        trailingIcon = {
            if (text.isNotEmpty()) {
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Clear, contentDescription = "Borrar $label") }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) onFocus() }
    )
}

@Composable
private fun Suggestions(
    suggestions: List<Place>,
    searching: Boolean,
    offerLocation: Boolean,
    onPick: (Place?) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        if (searching) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        LazyColumn {
            if (offerLocation) {
                item {
                    SuggestionRow("Tu ubicación", "Salir desde donde estás ahora") { onPick(null) }
                }
            }
            items(suggestions) { place ->
                SuggestionRow(place.name, place.detail) { onPick(place) }
            }
        }
    }
}

@Composable
private fun SuggestionRow(title: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail.isNotBlank()) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    HorizontalDivider()
}

// --------------------------------------------------------------- result

@Composable
private fun RouteResult(
    state: RouteUiState,
    position: LocationState.Available?,
    vehicle: Vehicle,
    onStationClick: (String) -> Unit
) {
    val route = state.route ?: return
    val prices = remember(state.stations) { state.stations.map { it.price }.sorted() }
    val cheap = prices.getOrNull(prices.size / 4)
    val expensive = prices.getOrNull(prices.size * 3 / 4)
    var selection by rememberSaveable(route) { mutableStateOf<String?>(null) }
    val points = remember(state.stations, cheap, expensive) {
        state.stations.mapNotNull { e ->
            val lat = e.station.latitude ?: return@mapNotNull null
            val lon = e.station.longitude ?: return@mapNotNull null
            MapPoint(
                e.station.id, lat, lon, formatDecimal(e.price, 3), priceLevel(e.price, cheap, expensive),
                brand = e.station.brand, price = e.price
            )
        }
    }
    val items = rememberLazyListState()
    // Tapping a map point takes to its row (header = 2 elements before the stations).
    LaunchedEffect(selection) {
        val i = state.stations.indexOfFirst { it.station.id == selection }
        if (i >= 0) items.animateScrollToItem(i + 2)
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(top = 8.dp)) {
        val mapHeight = maxHeight * 0.42f
        Column {
            StationsMap(
                points = points,
                user = position?.let { it.latitude to it.longitude },
                route = route.points,
                selectedItem = selection,
                onPointClick = { selection = it },
                framingKey = route,
                modifier = Modifier.fillMaxWidth().height(mapHeight)
            )
            LazyColumn(
                state = items,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.background(MaterialTheme.colorScheme.surface).navigationBarsPadding()
            ) {
                item { Summary(state, route.km, route.minutes, onStationClick) }
                item { RangeSection(state.legs, state.fuel, vehicle, route.km) }
                items(state.stations, key = { it.station.id }) { e ->
                    RouteRow(
                        e = e,
                        level = priceLevel(e.price, cheap, expensive),
                        selected = e.station.id == selection,
                        onClick = { onStationClick(e.station.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun Summary(state: RouteUiState, km: Double, minutes: Double, onStationClick: (String) -> Unit) {
    val hours = (minutes / 60).toInt()
    val rest = (minutes % 60).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "${state.stations.size} gasolineras de ${state.fuel.label}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )
        Text(
            "${km.roundToInt()} km · ${if (hours > 0) "$hours h " else ""}$rest min · " +
                "a menos de ${state.detourKm.roundToInt()} km de la carretera",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.cheapest?.let { m ->
            Text(
                "La más barata: ${m.station.brandLabel.ifBlank { "Gasolinera" }} en el km ${m.routeKm.roundToInt()} " +
                    "(${formatPrice(m.price)})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onStationClick(m.station.id) }
            )
        }
    }
}

/**
 * Legs without stations of the fuel. With LPG on a bifuel it is compared with the LPG range; with the rest, with that
 * of the primary tank. A warning is shown with margin: arriving on reserve is not enough.
 */
@Composable
private fun RangeSection(legs: List<LegWithoutStation>, fuel: FuelType, vehicle: Vehicle, totalKm: Double) {
    if (legs.isEmpty()) return
    val isLpg = fuel == FuelType.LPG
    val drivingRange = if (isLpg) vehicle.lpgRangeKm else vehicle.tankLiters / vehicle.consumptionL100 * 100.0
    val known = !isLpg || vehicle.bifuelLpg
    // The legs between two stations are the ones that force filling up earlier; start and destination are reported
    // apart.
    val inners = legs.filter { it.from != null && it.until != null }
    val length = (inners.ifEmpty { legs }).maxByOrNull { it.km } ?: return
    val dangerous = if (known) inners.filter { it.km > drivingRange * SAFE_RANGE_FRACTION } else emptyList()
    val withoutAny = legs.size == 1 && legs.single().from == null && legs.single().until == null

    val (background, text) = if (dangerous.isNotEmpty() || withoutAny) {
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(color = background, contentColor = text, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (dangerous.isNotEmpty() || withoutAny) {
                    Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (isLpg) "Autonomía con GLP" else "Tramos sin gasolinera",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            when {
                withoutAny -> Text(
                    "No hay ninguna en ${totalKm.roundToInt()} km. Prueba con más desvío o sal con el depósito lleno.",
                    style = MaterialTheme.typography.bodyMedium
                )
                else -> {
                    Text(
                        "Tramo más largo sin ninguna: ${length.km.roundToInt()} km" +
                            (length.from?.let { " (desde ${name(it)}, km ${it.routeKm.roundToInt()})" } ?: "") + ".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    legs.firstOrNull()?.let { firstItem ->
                        Text(
                            "La primera está a ${firstItem.km.roundToInt()} km de la salida; " +
                                "desde la última quedan ${legs.last().km.roundToInt()} km hasta el destino.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (!known) {
                        Text(
                            "Activa «Coche bifuel (GLP)» en Ajustes para comprobar si te llega la autonomía.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else if (dangerous.isEmpty()) {
                        Text(
                            "Con tu autonomía (unos ${drivingRange.roundToInt()} km) llegas sin problema entre gasolineras.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        dangerous.forEach { t ->
                            Text(
                                "⚠ ${t.km.roundToInt()} km sin ninguna: llena en ${t.from?.let(::name)} " +
                                    "(km ${t.from?.routeKm?.roundToInt()}). Tu autonomía es de unos ${drivingRange.roundToInt()} km.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun name(e: RouteStation): String {
    val brandLabel = e.station.brandLabel.ifBlank { "Gasolinera" }
    val locality = e.station.locality.titleFormat()
    return if (locality.isBlank()) brandLabel else "$brandLabel ($locality)"
}

@Composable
private fun RouteRow(e: RouteStation, level: PriceLevel, selected: Boolean, onClick: () -> Unit) {
    val g = e.station
    val brandLabel = g.brandLabel.ifBlank { "Gasolinera" }
    val locality = g.locality.titleFormat()
    val clock = LocalClock.current
    val now = remember(g.id, g.schedule) { clock.localNow() }
    val currentOpeningStatus = remember(g.id, g.schedule) { openingStatus(g.schedule, now) }
    val openingLabel = currentOpeningStatus?.let { openingText(it) } ?: if (g.opens24h) "Abierta · 24 h" else null

    val priceColors = LocalPriceColors.current
    val dotColor = when (currentOpeningStatus) {
        OpeningStatus.Open24h -> priceColors.cheap
        is OpeningStatus.Open -> {
            val nowMinute = now.hour * 60 + now.minute
            val diff = currentOpeningStatus.closesAtMinute - nowMinute
            val remainingMinutes = if (diff <= 0) diff + 24 * 60 else diff
            if (remainingMinutes in 1..60) priceColors.notice else priceColors.cheap
        }
        is OpeningStatus.Closed -> priceColors.expensive
        null -> if (g.opens24h) priceColors.cheap else null
    }

    val description = buildList {
        add("Kilómetro ${e.routeKm.roundToInt()}")
        add(brandLabel)
        if (locality.isNotBlank()) add(locality)
        add(formatPrice(e.price))
        add("a ${formatDistance(e.detourKm)} de la ruta")
        openingLabel?.let(::add)
    }.joinToString(", ")
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BrandLogo(brandLabel = g.brandLabel, size = 36.dp)

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    brandLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (locality.isNotBlank()) {
                    Text(
                        locality,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = "km ${e.routeKm.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text(
                            text = "+${formatDistance(e.detourKm)} desvío",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (dotColor != null && openingLabel != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(dotColor, CircleShape)
                                )
                                Text(
                                    text = openingLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            PricePill(price = e.price, level = level)
        }
    }
}
