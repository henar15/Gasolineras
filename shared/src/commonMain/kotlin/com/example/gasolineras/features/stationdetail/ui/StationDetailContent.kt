package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.platform.BannerAd
import com.example.gasolineras.core.platform.rememberBrowser
import com.example.gasolineras.core.platform.rememberShare
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.theme.components.sharedItem
import com.example.gasolineras.core.theme.components.sharedLimits
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.ui.components.levelColors
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.readableSchedule
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.explore.ui.ExploreUiState
import com.example.gasolineras.features.explore.ui.LocationState
import com.example.gasolineras.features.explore.ui.ProvincialAverage
import com.example.gasolineras.features.explore.ui.StationItem
import com.example.gasolineras.features.favorites.domain.FavoritesRepository
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock

private const val TOLERANCE = 0.005

/** What [readableSchedule] returns for "L-D: 24H". */
private const val SCHEDULE_24H = "Abierto 24 h"

/**
 * Complete detail of a station. Extracted for reuse both in [DetailScreen] and in the interactive map BottomSheet or
 * tablet panes.
 */
@Composable
fun StationDetailContent(
    station: Station,
    state: ExploreUiState,
    history: HistoryRepository,
    favorites: FavoritesRepository,
    onBack: (() -> Unit)? = null,
    onStationClick: (String) -> Unit,
    provinceAverage: ((province: String, fuel: FuelType) -> ProvincialAverage?)? = null,
    modifier: Modifier = Modifier,
    showBackAction: Boolean = onBack != null
) {
    val density = LocalDensity.current
    var barHeight by remember { mutableStateOf(0.dp) }

    val lat = station.latitude
    val lon = station.longitude
    val name = station.brandLabel.ifBlank { "Gasolinera" }
    // Without the trailing comma the Ministry sometimes sends ("CALLE JOSE PAULETE,").
    val address = station.address.trim().trimEnd(',').trim().titleFormat()
    val position = state.location as? LocationState.Available
    val distance = if (position != null && lat != null && lon != null) {
        distanceKm(position.latitude, position.longitude, lat, lon)
    } else {
        null
    }

    var fuel by remember(station.id) {
        mutableStateOf(
            state.filters.fuel.takeIf { it in station.prices }
                ?: station.prices.keys.minByOrNull { it.ordinal }
                ?: state.filters.fuel
        )
    }

    val averages = remember(station.id, state.date, state.provincialAverages, state.filters.fuel, provinceAverage) {
        station.prices.keys.associateWith { provFuel ->
            provinceAverage?.invoke(station.province, provFuel)
                ?: if (provFuel == state.filters.fuel) {
                    state.provincialAverages[station.provinceId]?.takeIf { it.samples >= 3 }
                } else {
                    null
                }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = barHeight + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val comparison = rememberComparison(station, fuel, averages[fuel], state)
            // Order by usefulness: what is looked for when opening the detail (price, is it worth it?, the other
            // fuels) before the evolution and the day-by-day analysis.
            Header(
                station = station,
                name = name,
                address = address,
                distance = distance,
                fuel = fuel,
                comparison = comparison,
                onClose = onBack.takeIf { showBackAction }
            )
            ComparisonLine(
                station = station,
                c = comparison,
                average = averages[fuel],
                tankLiters = state.filters.vehicle.tankLiters,
                onStationClick = onStationClick
            )
            PriceTable(
                station = station,
                selectedItem = fuel,
                averages = averages,
                onSelection = { fuel = it }
            )
            PriceTrend(station, fuel, history)
            BestDay(station, fuel, history)
            ReferenceInfo(station, state.date)
            BannerAd()
        }

        val favoritesList by favorites.items.collectAsStateWithLifecycle()
        ActionBar(
            station = station,
            name = name,
            address = address,
            fuel = fuel,
            isFavorite = favoritesList.any { it.id == station.id },
            onFavorite = { favorites.toggle(station, fuel) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { barHeight = with(density) { it.height.toDp() } }
        )

    }
}

// ------------------------------------------------------------------ header

/**
 * Logo, name and address on top (with the X on the right in the sheet, like Google Maps); below, the chips and the
 * price card. In the sheet it is the destination of the card container transform.
 */
@Composable
private fun Header(
    station: Station,
    name: String,
    address: String,
    distance: Double?,
    fuel: FuelType,
    comparison: Comparison,
    onClose: (() -> Unit)?
) {
    val clock = LocalClock.current
    val scope = LocalSheetAnimatedScope.current
    val locality = station.locality.titleFormat()
    val place = listOf(station.postalCode.trim(), locality).filter { it.isNotBlank() }.joinToString(" ")
    val directionLine = listOf(address, place).filter { it.isNotBlank() }.joinToString(" · ")
    val opening = remember(station.id) {
        openingStatus(station.schedule, clock.localNow())
    }

    Column(
        // Only in the sheet: in DetailScreen the whole screen is already the destination of "card-id".
        modifier = Modifier
            .fillMaxWidth()
            .sharedLimits("card-${station.id}", scope, MaterialTheme.shapes.medium),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BrandLogo(
                brandLabel = station.brandLabel,
                size = 44.dp,
                modifier = Modifier.sharedItem("logo-${station.id}", scope)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (directionLine.isNotBlank()) {
                    Text(
                        directionLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onClose != null) {
                // It eats the button margin: the X stays aligned with the edge and with the name.
                IconButton(onClick = onClose, modifier = Modifier.offset(x = 8.dp, y = (-4).dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar ficha")
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                opening?.let { OpeningChip(it) }
                distance?.let { Chip(formatDistance(it), Icons.Filled.Place) }
                when (station.margin) {
                    "D" -> Chip("Margen derecho")
                    "I" -> Chip("Margen izquierdo")
                }
            }
            PriceCard(
                fuel,
                comparison,
                Modifier
                    .widthIn(min = 120.dp, max = 168.dp)
                    .sharedLimits("precio-${station.id}", scope, MaterialTheme.shapes.large)
            )
        }
    }
}

@Composable
private fun OpeningChip(state: OpeningStatus) {
    val p = LocalPriceColors.current
    val (background, text) = when (state) {
        is OpeningStatus.Closed -> p.expensiveContainer to p.onExpensiveContainer
        else -> p.cheapContainer to p.onCheapContainer
    }
    Chip(openingText(state), Icons.Filled.DateRange, background, text)
}

@Composable
private fun Chip(
    text: String,
    icon: ImageVector? = null,
    background: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(shape = CircleShape, color = background, contentColor = content) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

// --------------------------------------------------------------- comparison

private class Comparison(
    val price: Double?,
    val level: PriceLevel,
    val rank: Int?,
    val total: Int,
    val cheapest: StationItem?
)

@Composable
private fun rememberComparison(
    station: Station,
    fuel: FuelType,
    average: ProvincialAverage?,
    state: ExploreUiState
): Comparison = remember(station.id, fuel, average, state.results, state.filters.fuel) {
    val price = station.prices[fuel]
    val around = if (fuel != state.filters.fuel) {
        emptyList()
    } else {
        state.results.sortedBy { it.price }.takeIf { l -> l.any { it.station.id == station.id } }.orEmpty()
    }
    val rank = around.indexOfFirst { it.station.id == station.id }.takeIf { it >= 0 }?.plus(1)
    val level = when {
        price == null -> PriceLevel.NORMAL
        rank != null && around.size >= 4 -> when {
            rank <= (around.size + 3) / 4 -> PriceLevel.CHEAP
            rank > around.size * 3 / 4 -> PriceLevel.EXPENSIVE
            else -> PriceLevel.NORMAL
        }
        average != null && abs(price - average.average) >= TOLERANCE ->
            if (price < average.average) PriceLevel.CHEAP else PriceLevel.EXPENSIVE
        else -> PriceLevel.NORMAL
    }
    Comparison(price, level, rank, around.size, around.firstOrNull())
}

@Composable
private fun PriceCard(fuel: FuelType, c: Comparison, modifier: Modifier = Modifier) {
    val (background, text) = levelColors(c.level)
    Surface(color = background, contentColor = text, shape = MaterialTheme.shapes.large, modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(fuel.label, style = MaterialTheme.typography.labelMedium, maxLines = 2)
            if (c.price == null) {
                Text("No disponible", style = MaterialTheme.typography.titleSmall)
                return@Column
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    formatDecimal(c.price, 3),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                Text(" €/L", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 4.dp))
            }
            c.rank?.let { rank ->
                Text(
                    if (rank == 1) "La más barata de ${c.total}" else "${rank}ª de ${c.total} en tu zona",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ComparisonLine(
    station: Station,
    c: Comparison,
    average: ProvincialAverage?,
    tankLiters: Int,
    onStationClick: (String) -> Unit
) {
    val price = c.price ?: return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val cheapest = c.cheapest
        if (cheapest != null && cheapest.station.id != station.id) {
            val diff = price - cheapest.price
            val name = cheapest.station.brandLabel.ifBlank { "Otra" }
            val place = cheapest.distanceKm?.let { " a ${formatDistance(it)}" }.orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$name$place cuesta ${formatDecimal(diff, 3)} €/L menos " +
                        "(${formatDecimal(diff * tankLiters, 2)} € en $tankLiters L)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onStationClick(cheapest.station.id) }) { Text("Ver") }
            }
        }
        if (average != null) {
            val diff = price - average.average
            val province = station.province.titleFormat()
            val p = LocalPriceColors.current
            val (text, color) = when {
                abs(diff) < TOLERANCE -> "En la media de $province" to MaterialTheme.colorScheme.onSurface
                diff < 0 -> "${formatDecimal(-diff, 2)} € menos que la media de $province" to p.cheap
                else -> "${formatDecimal(diff, 2)} € más que la media de $province" to p.expensive
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = color)
            Text(
                "Media ${formatPrice(average.average)} · ${average.samples} estaciones",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------- evolution

private sealed interface HistoryState {
    data object Loading : HistoryState
    data object Error : HistoryState
    data class Data(val points: List<PricePoint>) : HistoryState
}

@Composable
private fun PriceTrend(station: Station, fuel: FuelType, history: HistoryRepository) {
    val clock = LocalClock.current
    var state by remember(station.id, fuel) { mutableStateOf<HistoryState>(HistoryState.Loading) }
    var retries by remember { mutableIntStateOf(0) }
    LaunchedEffect(station.id, fuel, retries) {
        state = HistoryState.Loading
        val today = clock.localNow().date
        state = runSuspendCatching { history.history(station, fuel, today) }.fold(
            onSuccess = { points ->
                val actual = station.prices[fuel]?.let { PricePoint(today, it) }
                HistoryState.Data(points + listOfNotNull(actual))
            },
            onFailure = { HistoryState.Error }
        )
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Últimos 30 días",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                (state as? HistoryState.Data)?.points?.takeIf { it.size >= 2 }?.let { TrendChip(it) }
            }
            when (val e = state) {
                HistoryState.Loading -> Box(Modifier.fillMaxWidth().height(140.dp), Alignment.Center) {
                    LoadingIndicator()
                }
                HistoryState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "No se pudo cargar el histórico.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { retries++ }) { Text("Reintentar") }
                }
                is HistoryState.Data ->
                    if (e.points.size >= 2) {
                        PriceChart(e.points)
                    } else {
                        Text(
                            "El Ministerio no tiene histórico de este combustible aquí.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
            }
        }
    }
}

@Composable
private fun TrendChip(points: List<PricePoint>) {
    val diff = points.last().price - points.first().price
    val p = LocalPriceColors.current
    when {
        abs(diff) < TOLERANCE -> Chip("Estable")
        diff < 0 -> Chip("${formatDecimal(-diff, 3)} €", Icons.Filled.KeyboardArrowDown, p.cheapContainer, p.onCheapContainer)
        else -> Chip("${formatDecimal(diff, 3)} €", Icons.Filled.KeyboardArrowUp, p.expensiveContainer, p.onExpensiveContainer)
    }
}

// ------------------------------------------------------------ price table

@Composable
private fun PriceTable(
    station: Station,
    selectedItem: FuelType,
    averages: Map<FuelType, ProvincialAverage?>,
    onSelection: (FuelType) -> Unit
) {
    val haptics = rememberHaptics()
    val p = LocalPriceColors.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                "Todos los precios",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() }
            )
            Text(
                "Toca uno para verlo arriba. Flechas: respecto a la media de la provincia.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            val rows = station.prices.entries.sortedBy { it.key.ordinal }
            rows.forEachIndexed { i, (type, price) ->
                val highlighted = type == selectedItem
                val average = averages[type]?.average
                val arrow = when {
                    average == null || abs(price - average) < TOLERANCE -> null
                    price < average -> Icons.Filled.KeyboardArrowDown to p.cheap
                    else -> Icons.Filled.KeyboardArrowUp to p.expensive
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (highlighted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .clickable(role = Role.RadioButton) {
                            if (!highlighted) haptics.selection()
                            onSelection(type)
                        }
                        .semantics { selected = highlighted }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        type.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    arrow?.let { (icon, color) ->
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        formatPrice(price),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium
                    )
                }
                if (i < rows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------- reference

@Composable
private fun ReferenceInfo(station: Station, date: String) {
    // "Abierto 24 h" is already said by the header chip. Exact comparison (L-D:24H): a schedule with some 24 h range
    // still has detail to show.
    val schedule = readableSchedule(station.schedule)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (schedule != SCHEDULE_24H) {
            Text("Horario", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(schedule, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            "Datos del Ministerio para la Transición Ecológica · $date",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// --------------------------------------------------------- bottom bar

@Composable
private fun ActionBar(
    station: Station,
    name: String,
    address: String,
    fuel: FuelType,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val openNavigation = rememberBrowser()
    val share = rememberShare()
    val haptics = rememberHaptics()
    val lat = station.latitude
    val lon = station.longitude
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 8.dp, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    haptics.confirm()
                    if (lat != null && lon != null) openNavigation(lat, lon, name)
                },
                enabled = lat != null && lon != null,
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Icon(AppIcons.Directions, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cómo llegar", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(
                onClick = {
                    val price = station.prices[fuel]?.let { " · ${fuel.label}: ${formatPrice(it)}" }.orEmpty()
                    val mapInstance = if (lat != null && lon != null) "\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lon" else ""
                    share("$name$price\n$address, ${station.locality.titleFormat()}$mapInstance")
                },
                modifier = Modifier.size(56.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Compartir")
            }
            FavoriteButton(
                isFavorite = isFavorite,
                onChange = { fresh ->
                    haptics.toggle(fresh)
                    onFavorite()
                }
            )
        }
    }
}

/**
 * Favorite with morph, same pattern as FuelChip (and for the same reason without the M3 ToggleButton: its shape does
 * not bounce, the color jumps and it is announced as a checkbox). Circle → rounded square with an expressive spring;
 * color with effects; the heart crosses and grows from 0.8 to 1. Everything depends only on [isFavorite]: with
 * "Remove animations" it jumps to the final state.
 */
@Composable
private fun FavoriteButton(isFavorite: Boolean, onChange: (Boolean) -> Unit) {
    val expressive = remember { MotionScheme.expressive() }
    val scheme = MaterialTheme.colorScheme
    val progress by animateFloatAsState(if (isFavorite) 1f else 0f, expressive.fastSpatialSpec())
    // In dp and not in %: above 50 % the radius is clipped and the bounce would not show.
    val shape = RoundedCornerShape(lerp(BUTTON_HEIGHT / 2, 16.dp, progress).coerceAtLeast(0.dp))
    val background by animateColorAsState(
        if (isFavorite) scheme.primaryContainer else scheme.surfaceContainerHighest,
        expressive.fastEffectsSpec()
    )
    val content by animateColorAsState(
        if (isFavorite) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        expressive.fastEffectsSpec()
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(BUTTON_HEIGHT)
            .clip(shape)
            .background(background)
            // The description on the same node as the toggle: a single element for TalkBack.
            .semantics {
                contentDescription = "Favorita"
                stateDescription = if (isFavorite) "En favoritas" else "No está en favoritas"
            }
            .toggleable(value = isFavorite, role = Role.Switch, onValueChange = onChange)
    ) {
        AnimatedContent(
            targetState = isFavorite,
            transitionSpec = {
                (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.8f)) togetherWith
                    fadeOut(expressive.fastEffectsSpec())
            },
            contentAlignment = Alignment.Center
        ) { marked ->
            Icon(
                if (marked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = null,
                tint = content
            )
        }
    }
}

private val BUTTON_HEIGHT = 56.dp
