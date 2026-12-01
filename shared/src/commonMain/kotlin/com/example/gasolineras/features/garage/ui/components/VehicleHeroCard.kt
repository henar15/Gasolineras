package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.FuelFamilyShape
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.iconOf
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_edit_description
import com.example.gasolineras.resources.garage_hero_bifuel
import com.example.gasolineras.resources.garage_hero_tank
import com.example.gasolineras.resources.garage_range_label
import com.example.gasolineras.resources.garage_range_note
import com.example.gasolineras.resources.garage_range_note_bifuel
import com.example.gasolineras.resources.garage_range_value
import org.jetbrains.compose.resources.stringResource

/** The active car: icon, name, fuel, tank and consumption, and its theoretical range. */
@Composable
internal fun VehicleHeroCard(profile: VehicleProfile, drivingRangeKm: Int, onEdit: () -> Unit) {
    val texts = LocalFormatTexts.current
    val vehicle = profile.vehicle
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        // A-23: the neutral container of the other cards; the accent is left to the icon and the fuel shape.
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.card),
            verticalArrangement = Arrangement.spacedBy(Spacing.group)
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
                Spacer(Modifier.width(Spacing.group))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = texts.profileName(profile.name),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.item)
                    ) {
                        // A bifuel shows the gas shape: it is driven on LPG.
                        val fuel = if (vehicle.bifuelLpg) FuelType.LPG else profile.search.fuel
                        FuelFamilyShape(fuel.family, 14.dp)
                        Text(
                            text = if (vehicle.bifuelLpg) {
                                stringResource(Res.string.garage_hero_bifuel, texts.fuelLabel(vehicle.baseFuel))
                            } else {
                                texts.fuelLabel(profile.search.fuel)
                            },
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(Res.string.garage_hero_tank, vehicle.tankLiters, formatDecimal(vehicle.consumptionL100, 1)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(
                            Res.string.garage_edit_description,
                            texts.profileName(profile.name)
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                // Nested radius: extraLarge (36) minus the 16 dp padding of the card leaves 20 dp, the medium shape.
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(Spacing.card), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                    Text(
                        text = stringResource(Res.string.garage_range_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(Res.string.garage_range_value, drivingRangeKm),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            if (profile.vehicle.bifuelLpg) {
                                Res.string.garage_range_note_bifuel
                            } else {
                                Res.string.garage_range_note
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
