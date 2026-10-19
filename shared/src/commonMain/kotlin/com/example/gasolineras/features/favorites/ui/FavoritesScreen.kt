package com.example.gasolineras.features.favorites.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.platform.AlertsControl
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.theme.components.toDecimalText
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.ui.components.PricePill
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.favorites.domain.Favorite
import com.example.gasolineras.features.favorites.domain.FavoritesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class FavoritesUiState(
    val loading: Boolean = false,
    val error: AppError? = null,
    /** Current detail of each favorite (today's prices), by id. */
    val stations: Map<String, Station> = emptyMap()
)

/** Downloads only the provinces of the favorites to show their price today. */
class FavoritesViewModel(
    private val repository: StationRepository,
    private val favorites: FavoritesRepository
) : ViewModel() {
    private val _state = MutableStateFlow(FavoritesUiState())
    val state: StateFlow<FavoritesUiState> = _state.asStateFlow()

    fun load() {
        // The background job may have marked notices: the file is re-read.
        favorites.reload()
        val provinces = favorites.items.value.map { it.provinceId }.toSet()
        if (provinces.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runSuspendCatching { repository.load(LoadArea.Provinces(provinces)) }
                .onSuccess { listing ->
                    val ids = favorites.items.value.map { it.id }.toSet()
                    _state.update {
                        it.copy(
                            loading = false,
                            stations = listing.stations.filter { g -> g.id in ids }.associateBy(Station::id)
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.toAppError()) } }
        }
    }
}

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    favorites: FavoritesRepository,
    alerts: AlertsControl,
    onStationClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val items by favorites.items.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Favorite?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }
    // The background check only exists while there is some favorite with a threshold.
    LaunchedEffect(items) { alerts.scheduleWork(items.any { it.threshold != null }) }

    ToolScreen(title = "Favoritas y alertas", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.loading) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            if (items.isEmpty()) {
                NoFavorites(onExplore = onBack, modifier = Modifier.weight(1f))
                SnackbarHost(snackbar)
                return@Column
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                state.error?.let { error ->
                    item {
                        Text(
                            error.asString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                items(items, key = { it.id }) { f ->
                    FavoriteRow(
                        f = f,
                        station = state.stations[f.id],
                        alertsAvailable = alerts.available,
                        onClick = { onStationClick(f.id) },
                        onAlert = { editing = f },
                        onDelete = { favorites.removeItem(f.id) }
                    )
                }
                if (items.isNotEmpty() && !alerts.available) {
                    item {
                        Text(
                            "Los avisos de bajada de precio aún no están disponibles en este dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            SnackbarHost(snackbar)
        }
    }

    editing?.let { f ->
        AlertsDialog(
            f = f,
            station = state.stations[f.id],
            onSave = { fresh ->
                editing = null
                favorites.refresh(fresh.copy(notified = false))
                if (fresh.threshold != null) {
                    alerts.requestPermission { ok ->
                        if (!ok) {
                            scope.launch {
                                snackbar.showSnackbar("Sin permiso de notificaciones no podré avisarte")
                            }
                        }
                    }
                }
            },
            onClose = { editing = null }
        )
    }
}

/** Empty state: what this is and how to start (favorites are marked in the detail). */
@Composable
private fun NoFavorites(onExplore: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        Icon(
            Icons.Filled.FavoriteBorder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Text(
            "Aún no tienes favoritas",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            "Toca el corazón en la ficha de una gasolinera para seguir su precio y, si quieres, " +
                "recibir un aviso cuando baje del precio que elijas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        FilledTonalButton(onClick = onExplore, modifier = Modifier.padding(top = 8.dp)) {
            Text("Explorar gasolineras")
        }
    }
}

@Composable
private fun FavoriteRow(
    f: Favorite,
    station: Station?,
    alertsAvailable: Boolean,
    onClick: () -> Unit,
    onAlert: () -> Unit,
    onDelete: () -> Unit
) {
    val price = station?.prices?.get(f.fuel)
    val threshold = f.threshold

    val clock = LocalClock.current
    val now = remember(station?.id, station?.schedule) { clock.localNow() }
    val currentOpeningStatus = remember(station?.id, station?.schedule) {
        station?.schedule?.let { openingStatus(it, now) }
    }
    val openingLabel = currentOpeningStatus?.let { openingText(it) } ?: if (station?.opens24h == true) "Abierta · 24 h" else null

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
        null -> if (station?.opens24h == true) priceColors.cheap else null
    }

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BrandLogo(brandLabel = f.name, size = 36.dp)

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    f.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${f.locality.titleFormat()} · ${f.fuel.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val hasBadges = (dotColor != null && openingLabel != null) || (alertsAvailable && threshold != null)
                if (hasBadges) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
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
                    if (alertsAvailable && threshold != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "< ${formatPrice(threshold)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                    }
            }

            if (price != null) {
                val level = when {
                    threshold == null -> PriceLevel.NORMAL
                    price <= threshold -> PriceLevel.CHEAP
                    else -> PriceLevel.NORMAL
                }
                PricePill(price = price, level = level)
            }

            Row {
                if (alertsAvailable) {
                    IconButton(onClick = onAlert, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = "Aviso de precio de ${f.name}",
                            tint = if (threshold != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Quitar ${f.name} de favoritas",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertsDialog(
    f: Favorite,
    station: Station?,
    onSave: (Favorite) -> Unit,
    onClose: () -> Unit
) {
    val haptics = rememberHaptics()
    var fuel by remember { mutableStateOf(f.fuel) }
    val actual = station?.prices?.get(fuel)
    // By default, 2 cents below today's price.
    var text by remember(fuel) {
        mutableStateOf(
            f.threshold?.takeIf { fuel == f.fuel }?.let { formatDecimal(it, 3) }
                ?: actual?.let { formatDecimal(it - 0.02, 3) }.orEmpty()
        )
    }
    val threshold = text.toDecimalText()?.takeIf { it > 0 }
    val options: List<FuelType> = station?.prices?.keys?.sortedBy { it.ordinal } ?: listOf(f.fuel)

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Aviso de bajada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (options.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        options.forEach { c ->
                            FilterChip(selected = fuel == c, onClick = { fuel = c }, label = { Text(c.label) })
                        }
                    }
                }
                actual?.let {
                    Text("Hoy: ${formatPrice(it)}", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Avísame si baja de (€/L)") },
                    isError = text.isNotEmpty() && threshold == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    "Se comprueba unas 4 veces al día y avisa una vez por cada bajada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = threshold != null,
                onClick = {
                    haptics.confirm()
                    onSave(f.copy(fuel = fuel, threshold = threshold))
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                if (f.threshold != null) {
                    TextButton(onClick = {
                        haptics.confirm()
                        onSave(f.copy(threshold = null))
                    }) { Text("Quitar aviso") }
                }
                TextButton(onClick = onClose) { Text("Cancelar") }
            }
        }
    )
}
