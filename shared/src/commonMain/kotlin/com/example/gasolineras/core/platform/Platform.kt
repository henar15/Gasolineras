package com.example.gasolineras.core.platform

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.utils.GeoCoordinate

// ---------------------------------------------------------------------------
// Location: permission + reading the current position. Each platform implements it.
// ---------------------------------------------------------------------------

sealed interface LocationResult {
    data class Ok(val latitude: Double, val longitude: Double) : LocationResult
    data object PermissionDenied : LocationResult
    data object Unavailable : LocationResult
}

interface LocationService {
    /**
     * Asks for the permission if needed and returns the position. [onResult] may be called twice: first with the last
     * known position (if recent) and then with the fresh one.
     */
    fun request(onResult: (LocationResult) -> Unit)
}

@Composable
expect fun rememberLocationService(): LocationService

// ---------------------------------------------------------------------------
// Map with a single marker (Android: osmdroid/OpenStreetMap, iOS: MapKit).
// ---------------------------------------------------------------------------

/** [user] = user position (lat, lon) to paint next to the station, if known. */
@Composable
expect fun SingleStationMap(
    latitude: Double,
    longitude: Double,
    title: String,
    user: Pair<Double, Double>?,
    modifier: Modifier = Modifier
)

// ---------------------------------------------------------------------------
// Map with many stations (hundreds or thousands) and, optionally, a route.
// ---------------------------------------------------------------------------

/** [label] = short price ("1,459") shown when zooming in; [level] colors the point. */
data class MapPoint(
    val id: String,
    val lat: Double,
    val lon: Double,
    val label: String,
    val level: PriceLevel,
    /** Normalized brand (brandOf); empty = no logo. */
    val brand: String = "",
    /** Numeric price, to sort the pills from cheap to expensive. */
    val price: Double = 0.0
)

/**
 * Asks to move the camera: [point] null = to the user's position. Each distinct [id] is handled once. [framePoints] =
 * frame all the current points (search results); it takes precedence over [point].
 */
data class CameraRequest(val id: Int, val point: GeoCoordinate? = null, val framePoints: Boolean = false)

/**
 * @param route empty if there is no route to paint.
 * @param framingKey when it changes, the map frames all the points (or the route). The screen only changes it when
 *   the first data arrives; filters and search do NOT re-frame.
 * @param onCameraMovedByUser camera center after a user gesture (not after a framing).
 * @param cameraRequest moves the camera once for each new [CameraRequest.id]: to the user, to a point or framing the
 *   points. null = none (the route does not use it).
 */
@Composable
expect fun StationsMap(
    points: List<MapPoint>,
    user: Pair<Double, Double>?,
    route: List<GeoCoordinate>,
    selectedItem: String?,
    onPointClick: (String) -> Unit,
    framingKey: Any?,
    /** Area covered by the UI on top (the map attribution is placed inside). */
    contentPadding: PaddingValues = PaddingValues(),
    onCameraMovedByUser: (GeoCoordinate) -> Unit = {},
    cameraRequest: CameraRequest? = null,
    modifier: Modifier = Modifier
)

// ---------------------------------------------------------------------------
// Open the system maps app with directions to the destination.
// ---------------------------------------------------------------------------

@Composable
expect fun rememberBrowser(): (latitude: Double, longitude: Double, name: String) -> Unit

// ---------------------------------------------------------------------------
// Status/navigation bar icons matching the theme chosen in the app (not the system one).
// ---------------------------------------------------------------------------

@Composable
expect fun ApplySystemBars(dark: Boolean)

// ---------------------------------------------------------------------------
// System "back" button/gesture. Android: BackHandler. iOS has no system back.
// ---------------------------------------------------------------------------

/** While [active], the system back calls [onBack] instead of leaving the screen. */
@Composable
expect fun HandleBack(active: Boolean, onBack: () -> Unit)

// ---------------------------------------------------------------------------
// Share text with the native system sheet.
// ---------------------------------------------------------------------------

@Composable
expect fun rememberShare(): (text: String) -> Unit
