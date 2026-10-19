package com.example.gasolineras.features.garage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.costPer100Km
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.domain.spendByMonth
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.theme.components.toDecimalText
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.garage.domain.RefuelsRepository
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private val MONTHS = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

@Composable
fun RefuelsScreen(
    repository: RefuelsRepository,
    vehicle: Vehicle,
    onBack: () -> Unit
) {
    val refuels by repository.items.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberHaptics()

    ToolScreen(
        title = "Mis repostajes",
        onBack = onBack,
        floating = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Añadir") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Summary(refuels) }
            if (refuels.isEmpty()) {
                item {
                    Text(
                        "Apunta cada repostaje con los km del cuentakilómetros y la app calculará tu consumo " +
                            "real (entre dos llenados completos) y lo que gastas al mes. En un bifuel, la " +
                            "comparativa con GLP usará esos consumos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(refuels, key = { it.id }) { r ->
                RefuelRow(
                    r,
                    onDelete = {
                        haptics.confirm()
                        repository.delete(r.id)
                    }
                )
            }
        }
    }

    if (adding) {
        val options = if (vehicle.bifuelLpg) {
            listOf(FuelType.LPG, vehicle.baseFuel)
        } else {
            FuelType.entries.filter { it.primary }
        }
        NewRefuelSheet(
            options = options,
            last = refuels.firstOrNull(),
            onSave = {
                repository.add(it)
                adding = false
            },
            onClose = { adding = false }
        )
    }
}

@Composable
private fun Summary(refuels: List<Refuel>) {
    val fuels = remember(refuels) { refuels.map { it.fuel }.distinct() }
    val months = remember(refuels) { spendByMonth(refuels) }
    val cost = remember(refuels) { costPer100Km(refuels) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            fuels.forEach { c ->
                val real = realConsumption(refuels, c)
                Metric(
                    title = "Consumo ${c.label}",
                    value = real?.let { "${formatDecimal(it.l100, 1)} L/100" } ?: "—",
                    detail = real?.let { "en ${it.km} km" } ?: "Faltan dos llenados con km"
                )
            }
            cost?.let { Metric("Coste", "${formatDecimal(it, 2)} €/100", "todo lo repostado") }
            months.firstOrNull()?.let { m ->
                Metric("Gasto en ${MONTHS[m.month - 1]}", "${formatDecimal(m.amount, 2)} €", "${formatDecimal(m.liters, 1)} L")
            }
        }
        if (months.size > 1) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Por meses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    months.take(6).forEach { m ->
                        Row {
                            Text("${MONTHS[m.month - 1].replaceFirstChar { it.uppercase() }} ${m.year}", Modifier.weight(1f))
                            Text("${formatDecimal(m.amount, 2)} €", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(title: String, value: String, detail: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.width(156.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 2)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(detail, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun RefuelRow(r: Refuel, onDelete: () -> Unit) {
    val date = remember(r.dateMs) {
        Instant.fromEpochMilliseconds(r.dateMs).toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${formatDecimal(r.amount, 2)} € · ${formatDecimal(r.liters, 2)} L de ${r.fuel.label}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    listOfNotNull(
                        "${date.day}/${date.month.number}/${date.year}",
                        "${formatDecimal(r.pricePerLiter, 3)} €/L",
                        r.odometerKm?.let { "$it km" },
                        if (r.full) "lleno" else "parcial"
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Borrar repostaje") }
        }
    }
}
