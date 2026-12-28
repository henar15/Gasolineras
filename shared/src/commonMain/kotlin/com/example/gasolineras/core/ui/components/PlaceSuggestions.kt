package com.example.gasolineras.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_suggestion_location_detail
import com.example.gasolineras.resources.route_suggestion_location_title
import org.jetbrains.compose.resources.stringResource

/** The places found for the text typed; at the origin, "your location" comes first when it is known. */
@Composable
fun PlaceSuggestions(
    suggestions: List<Place>,
    searching: Boolean,
    offerLocation: Boolean,
    onPick: (Place?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().padding(top = Spacing.item)) {
        if (searching) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen))
        LazyColumn {
            if (offerLocation) {
                item {
                    SuggestionRow(
                        title = stringResource(Res.string.route_suggestion_location_title),
                        detail = stringResource(Res.string.route_suggestion_location_detail),
                        onClick = { onPick(null) }
                    )
                }
            }
            items(suggestions) { place ->
                SuggestionRow(title = place.name, detail = place.detail, onClick = { onPick(place) })
            }
        }
    }
}

@Composable
private fun SuggestionRow(title: String, detail: String, onClick: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = Spacing.screen, vertical = Spacing.group),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Spacing.group))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider()
    }
}
