package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.features.explore.ui.ExploreUiState
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.explore_clear_filters
import com.example.gasolineras.resources.explore_loading_area_text
import com.example.gasolineras.resources.explore_loading_area_title
import com.example.gasolineras.resources.explore_loading_location_text
import com.example.gasolineras.resources.explore_loading_location_title
import com.example.gasolineras.resources.explore_loading_spain_text
import com.example.gasolineras.resources.explore_loading_spain_title
import com.example.gasolineras.resources.explore_no_data
import com.example.gasolineras.resources.explore_no_results_hint
import com.example.gasolineras.resources.explore_no_results_title
import com.example.gasolineras.resources.explore_view_all_spain
import org.jetbrains.compose.resources.stringResource

// -------------------------------------------------------------- states

@Composable
internal fun InitialLoad(location: LocationState, modifier: Modifier = Modifier) {
    val (title, text) = when (location) {
        LocationState.Unknown, LocationState.Requesting ->
            stringResource(Res.string.explore_loading_location_title) to
                stringResource(Res.string.explore_loading_location_text)
        is LocationState.Available ->
            stringResource(Res.string.explore_loading_area_title) to
                stringResource(Res.string.explore_loading_area_text)
        else ->
            stringResource(Res.string.explore_loading_spain_title) to
                stringResource(Res.string.explore_loading_spain_text)
    }
    Message(title = title, text = text, icon = null, modifier = modifier) {}
}

@Composable
internal fun Message(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = AppIcons.Pump,
    actions: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Spacing.card),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.item)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            actions()
        }
    }
}

@Composable
internal fun NoResults(
    state: ExploreUiState,
    onViewAll: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasFilters = state.activeFilters > 0 || state.filters.search.isNotBlank()
    Message(
        title = stringResource(Res.string.explore_no_results_title),
        text = stringResource(if (hasFilters) Res.string.explore_no_results_hint else Res.string.explore_no_data),
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
            // With text the search already covers all Spain: the button would change nothing.
            if (state.filters.radiusKm != null && state.filters.search.isBlank()) {
                Button(onClick = onViewAll) { Text(stringResource(Res.string.explore_view_all_spain)) }
            }
            if (hasFilters) {
                Button(onClick = onClear) { Text(stringResource(Res.string.explore_clear_filters)) }
            }
        }
    }
}
