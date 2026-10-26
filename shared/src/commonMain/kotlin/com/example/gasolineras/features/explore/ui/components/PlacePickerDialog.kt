package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.ui.components.PlaceField
import com.example.gasolineras.core.ui.components.PlaceSuggestions
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.place_picker_field
import com.example.gasolineras.resources.place_picker_later
import com.example.gasolineras.resources.place_picker_placeholder
import com.example.gasolineras.resources.place_picker_text
import com.example.gasolineras.resources.place_picker_title
import org.jetbrains.compose.resources.stringResource

/**
 * Asks where to look for stations when there is no location: a city or street and the maximum distance. Choosing a
 * place confirms it; closing it without one leaves the chip that opens it again.
 */
@Composable
internal fun PlacePickerDialog(
    query: String,
    places: List<Place>,
    searching: Boolean,
    radiusKm: Int?,
    onQueryChange: (String) -> Unit,
    onPick: (Place) -> Unit,
    onRadiusChange: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.place_picker_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.place_picker_text), style = MaterialTheme.typography.bodyMedium)
                PlaceField(
                    label = stringResource(Res.string.place_picker_field),
                    text = query,
                    empty = stringResource(Res.string.place_picker_placeholder),
                    onText = onQueryChange,
                    onFocus = {},
                    onDelete = { onQueryChange("") }
                )
                RadiusSelector(selected = radiusKm, enabled = true, onChange = onRadiusChange)
                PlaceSuggestions(
                    suggestions = places,
                    searching = searching,
                    offerLocation = false,
                    onPick = { it?.let(onPick) },
                    modifier = Modifier.heightIn(max = 240.dp)
                )
            }
        },
        // No confirm button: choosing a place confirms.
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.place_picker_later)) }
        }
    )
}
