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
import com.example.gasolineras.features.explore.ui.ExploreUiState

// -------------------------------------------------------------- states

@Composable
internal fun InitialLoad(location: LocationState, modifier: Modifier = Modifier) {
    val (title, text) = when (location) {
        LocationState.Unknown, LocationState.Requesting ->
            "Buscando tu ubicación…" to "Así solo descargamos los precios de tu zona."
        is LocationState.Available ->
            "Descargando precios de tu zona…" to "Después se guardan en el móvil y la app abre al instante."
        else -> "Descargando precios de toda España…" to
            "Sin ubicación hay que bajar el listado completo (~12 MB); la primera vez tarda unos segundos."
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
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
        title = "No hay gasolineras con este criterio",
        text = if (hasFilters) "Prueba a ampliar el radio o quitar marcas o filtros." else "No se encontraron datos.",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // With text the search already covers all Spain: the button would change nothing.
            if (state.filters.radiusKm != null && state.filters.search.isBlank()) {
                Button(onClick = onViewAll) { Text("Ver toda España") }
            }
            if (hasFilters) {
                Button(onClick = onClear) { Text("Limpiar filtros") }
            }
        }
    }
}
