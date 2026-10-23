package com.example.gasolineras.core.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.map_unavailable_web
import org.jetbrains.compose.resources.stringResource

// Maps: there is no map on web yet (the multiplatform map is its own block). Both maps show a placeholder.

@Composable
actual fun SingleStationMap(
    latitude: Double,
    longitude: Double,
    title: String,
    user: Pair<Double, Double>?,
    modifier: Modifier
) {
    MapPlaceholder(modifier)
}

@Composable
actual fun StationsMap(
    points: List<MapPoint>,
    user: Pair<Double, Double>?,
    route: List<GeoCoordinate>,
    selectedItem: String?,
    onPointClick: (String) -> Unit,
    framingKey: Any?,
    contentPadding: PaddingValues,
    onCameraMovedByUser: (GeoCoordinate) -> Unit,
    cameraRequest: CameraRequest?,
    modifier: Modifier
) {
    MapPlaceholder(modifier.padding(contentPadding))
}

@Composable
private fun MapPlaceholder(modifier: Modifier = Modifier) {
    Box(modifier = modifier.padding(16.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.map_unavailable_web),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
