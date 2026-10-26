package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.no_location_chip
import org.jetbrains.compose.resources.stringResource

/** Offers the place picker again once it was closed without choosing a place. */
@Composable
internal fun NoLocationChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    AssistChip(
        onClick = onClick,
        label = { Text(stringResource(Res.string.no_location_chip), maxLines = 1) },
        leadingIcon = { Icon(Icons.Filled.Place, contentDescription = null) },
        // 48 dp touch target.
        modifier = modifier.heightIn(min = 48.dp)
    )
}
