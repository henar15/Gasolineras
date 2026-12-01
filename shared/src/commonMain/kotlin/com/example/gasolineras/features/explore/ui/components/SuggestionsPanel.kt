package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.explore.domain.Suggestions
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.suggestions_empty
import com.example.gasolineras.resources.suggestions_only_brand
import org.jetbrains.compose.resources.stringResource

/** Search panel content: brands, places (Photon) and loaded stations. */
@Composable
internal fun SuggestionsPanel(
    suggestions: Suggestions,
    fuel: FuelType,
    active: Boolean,
    onBrand: (String) -> Unit,
    onStation: (String) -> Unit,
    onPlace: (Place) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.tight)
    ) {
        // Separates the field from the suggestions inside the same container.
        HorizontalDivider(Modifier.padding(horizontal = Spacing.screen), thickness = 0.5.dp)
        Spacer(Modifier.height(Spacing.tight))
        val hasBrands = suggestions.brands.isNotEmpty()
        val hasStations = suggestions.stations.isNotEmpty()
        val hasPlaces = suggestions.places.isNotEmpty() || suggestions.searchingPlaces
        if (hasBrands) {
            suggestions.brands.forEach { brand ->
                PanelRow(active = active, onClick = { onBrand(brand) }, start = {
                    Icon(AppIcons.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text(
                        stringResource(Res.string.suggestions_only_brand, brand.titleFormat()),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        // Places before stations: whoever types a city wants to go there, not to a street with that name.
        if (hasPlaces) {
            if (hasBrands) PanelSeparator()
            if (suggestions.searchingPlaces) {
                LinearWavyProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.screen, vertical = Spacing.item)
                )
            }
            suggestions.places.forEach { place ->
                PanelRow(active = active, onClick = { onPlace(place) }, start = {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text(
                        place.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (place.detail.isNotBlank()) {
                        Text(
                            place.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (hasStations) {
            if (hasBrands || hasPlaces) PanelSeparator()
            suggestions.stations.forEach { item ->
                val g = item.station
                PanelRow(
                    active = active,
                    onClick = { onStation(g.id) },
                    start = { BrandLogo(g.brandLabel, size = 28.dp) },
                    end = {
                        Text(
                            formatPrice(item.price, fuel),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                ) {
                    Text(
                        g.brandLabel.titleFormat(),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        g.locality.titleFormat(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (suggestions.emptyState) {
            Text(
                stringResource(Res.string.suggestions_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.group)
            )
        }
    }
}

@Composable
internal fun PanelSeparator() {
    HorizontalDivider(Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.tight), thickness = 0.5.dp)
}

@Composable
internal fun PanelRow(
    active: Boolean,
    onClick: () -> Unit,
    start: @Composable () -> Unit,
    end: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = active, onClick = onClick)
            .padding(horizontal = Spacing.screen, vertical = Spacing.group),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { start() }
        Spacer(Modifier.width(Spacing.group))
        Column(Modifier.weight(1f)) { content() }
        if (end != null) {
            Spacer(Modifier.width(Spacing.item))
            end()
        }
    }
}
