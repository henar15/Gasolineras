package com.example.gasolineras.features.garage.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.costPer100Km
import com.example.gasolineras.core.domain.estimatedRangeKm
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.domain.spendByMonth
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.iconOf
import com.example.gasolineras.core.ui.components.profileSummary
import com.example.gasolineras.core.utils.formatDecimal

private val MONTH_NAMES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

@Composable
fun GarageScreen(
    profiles: Profiles,
    refuels: List<Refuel>,
    onActivate: (String) -> Unit,
    /** null = coche nuevo. */
    onEdit: (String?) -> Unit,
    onViewRefuels: () -> Unit,
    onViewLpg: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val profile = profiles.active
    val vehicle = profile.vehicle
    val drivingRange = remember(vehicle.tankLiters, vehicle.consumptionL100) {
        estimatedRangeKm(vehicle.tankLiters, vehicle.consumptionL100)
    }

    val months = remember(refuels) { spendByMonth(refuels) }
    val lastMonth = months.firstOrNull()
    val effectiveFuel = remember(refuels, vehicle, profile.search.fuel) {
        if (vehicle.bifuelLpg) vehicle.baseFuel else refuels.firstOrNull()?.fuel ?: profile.search.fuel
    }
    val consumption = remember(refuels, effectiveFuel) {
        realConsumption(refuels, effectiveFuel)
    }
    val cost = remember(refuels) { costPer100Km(refuels) }

    if (onBack != null) {
        ToolScreen(title = "Mi Coche", onBack = onBack) { padding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GarageBody(
                    profiles = profiles,
                    drivingRange = drivingRange,
                    refuels = refuels,
                    lastMonth = lastMonth,
                    consumption = consumption,
                    cost = cost,
                    onActivate = onActivate,
                    onEdit = onEdit,
                    onViewRefuels = onViewRefuels,
                    onViewLpg = onViewLpg
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Mi Coche",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            GarageBody(
                profiles = profiles,
                drivingRange = drivingRange,
                refuels = refuels,
                lastMonth = lastMonth,
                consumption = consumption,
                cost = cost,
                onActivate = onActivate,
                onEdit = onEdit,
                onViewRefuels = onViewRefuels,
                onViewLpg = onViewLpg
            )
        }
    }
}

@Composable
private fun GarageBody(
    profiles: Profiles,
    drivingRange: Int,
    refuels: List<Refuel>,
    lastMonth: com.example.gasolineras.core.domain.MonthlySpend?,
    consumption: com.example.gasolineras.core.domain.RealConsumption?,
    cost: Double?,
    onActivate: (String) -> Unit,
    onEdit: (String?) -> Unit,
    onViewRefuels: () -> Unit,
    onViewLpg: () -> Unit
) {
        val profile = profiles.active
        val vehicle = profile.vehicle
        // Tarjeta Héroe del Vehículo
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(iconOf(profile.type), contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (vehicle.bifuelLpg) {
                                "${vehicle.baseFuel.label} + GLP (Bifuel)"
                            } else {
                                profile.search.fuel.label
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${vehicle.tankLiters} L depósito · ${formatDecimal(vehicle.consumptionL100, 1)} L/100 km",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(onClick = { onEdit(profile.id) }) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Editar ${profile.name}",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Autonomía estimada",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "~$drivingRange km",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Teórica con depósito lleno según tu consumo configurado",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        GarageProfiles(profiles = profiles, onActivate = onActivate, onEdit = onEdit)

        // Tarjeta Interactiva: Mis Repostajes
        Card(
            onClick = onViewRefuels,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(AppIcons.Pump, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Mis Repostajes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (refuels.isEmpty()) {
                    Text(
                        text = "Apunta tus repostajes con los km para calcular tu consumo real L/100 y coste/km.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = onViewRefuels,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Text("Registrar primer repostaje")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (lastMonth != null) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Gasto ${MONTH_NAMES.getOrElse(lastMonth.month - 1) { "" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${formatDecimal(lastMonth.amount, 2)} €",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${formatDecimal(lastMonth.liters, 1)} L repostados",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Consumo real",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (consumption != null) {
                                Text(
                                    text = "${formatDecimal(consumption.l100, 1)} L/100",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "en ${consumption.km} km",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Faltan datos",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Faltan dos llenados con km",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (cost != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Coste medio acumulado: ${formatDecimal(cost, 2)} \u20ac / 100 km",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tarjeta Interactiva: ¿Me conviene el GLP?
        Card(
            onClick = onViewLpg,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("💡", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "¿Me conviene el GLP?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = if (vehicle.bifuelLpg) {
                        "Tu vehículo ya es Bifuel. Comprueba cuánto ahorras respecto a circular solo con gasolina o diésel."
                    } else {
                        "Calcula si te compensa adaptar tu vehículo a GLP según tus kilómetros anuales y consumo."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

/** Todos los perfiles: tocar uno lo activa, el lapiz lo edita y al final se anade otro. */
@Composable
private fun GarageProfiles(profiles: Profiles, onActivate: (String) -> Unit, onEdit: (String?) -> Unit) {
    val haptics = rememberHaptics()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                text = "Mis coches",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Column(Modifier.selectableGroup()) {
                profiles.items.forEach { p ->
                    val chosen = p.id == profiles.activeId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .selectable(
                                selected = chosen,
                                role = Role.RadioButton,
                                onClick = {
                                    if (!chosen) {
                                        haptics.selection()
                                        onActivate(p.id)
                                    }
                                }
                            )
                            .padding(start = 16.dp, end = 4.dp)
                    ) {
                        Icon(iconOf(p.type), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                profileSummary(p),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // La fila entera es el control; el radio solo lo muestra.
                        RadioButton(selected = chosen, onClick = null)
                        IconButton(onClick = { onEdit(p.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar ${p.name}")
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { onEdit(null) }
                    .padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Text("A\u00f1adir coche", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
