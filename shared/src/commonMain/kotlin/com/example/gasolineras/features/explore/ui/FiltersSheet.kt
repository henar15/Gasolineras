@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.gasolineras.features.explore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import com.example.gasolineras.core.theme.components.rememberFullSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.BRAND_OTHERS
import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.RADII_KM
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.filters_all
import com.example.gasolineras.resources.filters_brand
import com.example.gasolineras.resources.filters_brand_others
import com.example.gasolineras.resources.filters_brands_selected
import com.example.gasolineras.resources.filters_clear
import com.example.gasolineras.resources.filters_max_price
import com.example.gasolineras.resources.filters_max_price_value
import com.example.gasolineras.resources.filters_no_limit
import com.example.gasolineras.resources.filters_only_24h
import com.example.gasolineras.resources.filters_radius
import com.example.gasolineras.resources.filters_radius_help
import com.example.gasolineras.resources.filters_title
import com.example.gasolineras.resources.filters_view_results
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

private const val MAX_PRICE_CAP = 2.5f

@Composable
fun FiltersSheet(
    filters: Filters,
    availableBrands: List<String>,
    locationAvailable: Boolean,
    onRadiusChange: (Int?) -> Unit,
    onMaxPriceChange: (Double?) -> Unit,
    onOnly24hChange: (Boolean) -> Unit,
    onBrandToggle: (String) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberFullSheetState(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                stringResource(Res.string.filters_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Section(
                title = stringResource(Res.string.filters_radius),
                help = if (locationAvailable) null else stringResource(Res.string.filters_radius_help)
            ) {
                // Connected button group (M3 Expressive): a single choice among few options.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    RADII_KM.forEachIndexed { i, radius ->
                        ToggleButton(
                            checked = radius == filters.radiusKm,
                            onCheckedChange = { onRadiusChange(radius) },
                            enabled = locationAvailable,
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                RADII_KM.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (radius == null) stringResource(Res.string.filters_all) else "$radius",
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Section(
                title = stringResource(Res.string.filters_max_price),
                help = filters.maxPrice
                    ?.let { stringResource(
                            Res.string.filters_max_price_value,
                            formatDecimal(it, 2),
                            filters.fuel.priceUnit.symbol
                        ) }
                    ?: stringResource(Res.string.filters_no_limit)
            ) {
                Slider(
                    value = filters.maxPrice?.toFloat() ?: MAX_PRICE_CAP,
                    onValueChange = { v ->
                        onMaxPriceChange(
                            if (v >= MAX_PRICE_CAP - 0.001f) null else (v * 100).roundToInt() / 100.0
                        )
                    },
                    valueRange = 1.0f..MAX_PRICE_CAP,
                    steps = 29
                )
            }

            // The whole row is the touch target and TalkBack announces it as a switch with its text.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = filters.only24h, role = Role.Switch, onValueChange = onOnly24hChange)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(Res.string.filters_only_24h), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = filters.only24h, onCheckedChange = null)
            }

            if (availableBrands.isNotEmpty()) {
                Section(
                    title = stringResource(Res.string.filters_brand),
                    help = if (filters.brands.isEmpty()) {
                        stringResource(Res.string.filters_all)
                    } else {
                        stringResource(Res.string.filters_brands_selected, filters.brands.size)
                    }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableBrands.forEach { brand ->
                            FilterChip(
                                selected = brand in filters.brands,
                                onClick = { onBrandToggle(brand) },
                                label = {
                                    Text(
                                        if (brand == BRAND_OTHERS) {
                                            stringResource(Res.string.filters_brand_others)
                                        } else {
                                            brand
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.filters_clear))
                }
                Button(onClick = onClose, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.filters_view_results))
                }
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    help: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (help != null) {
                Text(
                    help,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        content()
    }
}
