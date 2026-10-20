package com.example.gasolineras.core.platform

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.gasolineras.core.theme.LocalDarkTheme
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.map_attribution
import com.example.gasolineras.resources.map_my_location
import org.jetbrains.compose.resources.stringResource
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

/**
 * IGN (Instituto Geografico Nacional) base map through WMTS: open data CC BY 4.0, no key, and it only covers Spain,
 * which is exactly what the app needs. The public OpenStreetMap server blocks (403) apps that do not follow its
 * policy, and the CARTO styles now require a key.
 */
/** Credit the IGN asks for (CC BY 4.0): a proper name, not a translatable text. */
internal const val IGN_ATTRIBUTION = "© IGN España"

internal object IgnTiles : OnlineTileSourceBase(
    "IGNBase", 0, 19, 256, ".jpeg",
    arrayOf("https://www.ign.es/wmts/ign-base"),
    IGN_ATTRIBUTION
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        baseUrl + "?service=WMTS&request=GetTile&version=1.0.0&layer=IGNBaseTodo&style=default" +
            "&format=image/jpeg&tilematrixset=GoogleMapsCompatible" +
            "&tilematrix=${MapTileIndex.getZoom(pMapTileIndex)}" +
            "&tilerow=${MapTileIndex.getY(pMapTileIndex)}" +
            "&tilecol=${MapTileIndex.getX(pMapTileIndex)}"
}

/**
 * Dark mode without a second tile provider (the free dark styles now require a key): the lightness is inverted and
 * then the hue is rotated 180 degrees, like CSS `invert + hue-rotate`. That way water stays blue, parks green and
 * highways orange; only inverting (what we had before) left water brown and roads blue. Saturation is lowered a bit
 * and the range compressed so the background is dark gray and not pure black. Compared on real IGN tiles.
 */
internal val DARK_FILTER = ColorMatrixColorFilter(
    ColorMatrix().apply {
        setSaturation(0.8f)
        // Invert.
        postConcat(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        // Rotate the hue 180 degrees keeping the luminance (gives every color back its original hue).
        postConcat(
            ColorMatrix(
                floatArrayOf(
                    -0.574f, 1.430f, 0.144f, 0f, 0f,
                    0.426f, 0.430f, 0.144f, 0f, 0f,
                    0.426f, 1.430f, -0.856f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        // Less contrast: black -> very dark gray, white -> light gray (no glare).
        postConcat(
            ColorMatrix(
                floatArrayOf(
                    0.86f, 0f, 0f, 0f, 20f,
                    0f, 0.86f, 0f, 0f, 20f,
                    0f, 0f, 0.86f, 0f, 20f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
)

internal val DARK_LOADING_BACKGROUND = android.graphics.Color.rgb(36, 38, 40)
internal val DARK_LOADING_LINE = android.graphics.Color.rgb(50, 53, 56)
internal val LIGHT_LOADING_BACKGROUND = android.graphics.Color.rgb(236, 236, 232)
internal val LIGHT_LOADING_LINE = android.graphics.Color.rgb(222, 222, 216)

private var configured = false

internal fun configureOsmdroid(context: Context) {
    if (configured) return
    // osmdroid requires its own user agent and a writable cache folder.
    Configuration.getInstance().apply {
        userAgentValue = context.packageName
        val base = File(context.cacheDir, "osmdroid")
        osmdroidBasePath = base
        osmdroidTileCache = File(base, "tiles")
    }
    configured = true
}

@Composable
actual fun SingleStationMap(
    latitude: Double,
    longitude: Double,
    title: String,
    user: Pair<Double, Double>?,
    modifier: Modifier
) {
    val context = LocalContext.current
    val dark = LocalDarkTheme.current // app theme, not the system one
    val pinColor = MaterialTheme.colorScheme.primary.toArgb()
    val borderColor = MaterialTheme.colorScheme.onPrimary.toArgb()

    val mapView = remember {
        configureOsmdroid(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setTileSource(IgnTiles)
            isTilesScaledToDpi = true
            minZoomLevel = 5.0
        }
    }
    val marker = remember { Marker(mapView).apply { setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER) } }

    LaunchedEffect(dark) {
        mapView.overlayManager.tilesOverlay.apply {
            setColorFilter(if (dark) DARK_FILTER else null)
            // Grid shown while tiles arrive: dark in dark mode (otherwise it flashes).
            loadingBackgroundColor = if (dark) DARK_LOADING_BACKGROUND else LIGHT_LOADING_BACKGROUND
            loadingLineColor = if (dark) DARK_LOADING_LINE else LIGHT_LOADING_LINE
        }
        mapView.invalidate()
    }

    LaunchedEffect(pinColor, borderColor) { marker.icon = pin(context, pinColor, borderColor) }

    // User dot: smaller and in the tertiary color, so it does not compete with the station.
    val myLocation = stringResource(Res.string.map_my_location)
    val userMarker = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
            this.title = myLocation
        }
    }
    LaunchedEffect(user) {
        if (user == null) {
            mapView.overlays.remove(userMarker)
        } else {
            userMarker.icon = locationMarker(context)
            userMarker.position = GeoPoint(user.first, user.second)
            // Below the station if they overlap.
            if (userMarker !in mapView.overlays) mapView.overlays.add(0, userMarker)
        }
        mapView.invalidate()
    }

    // Only re-frames if the station changes: the user's pan/zoom survives recompositions.
    LaunchedEffect(latitude, longitude, title) {
        val station = GeoPoint(latitude, longitude)
        marker.position = station
        marker.title = title
        if (marker !in mapView.overlays) mapView.overlays.add(marker)
        val near = user?.let { distanceKm(it.first, it.second, latitude, longitude) <= FRAME_ALL_KM }
        if (user != null && near == true) {
            // Near: frame both points, so the distance is understood without reading it.
            val box = BoundingBox.fromGeoPoints(listOf(station, GeoPoint(user.first, user.second)))
            val frame = {
                // Wide margin: the status bar covers the top and the detail sheet the bottom.
                mapView.zoomToBoundingBox(box.increaseByScale(2.6f), false)
                mapView.controller.setZoom(mapView.zoomLevelDouble.coerceAtMost(17.0))
            }
            if (mapView.width > 0) frame() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> frame() }
        } else {
            mapView.controller.setZoom(16.5)
            mapView.controller.setCenter(station)
        }
        mapView.invalidate()
    }

    // Real lifecycle of the Activity (pauses tile downloads in the background).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Text(
            stringResource(Res.string.map_attribution),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Above the detail sheet, which overlaps the bottom of the map.
                .padding(end = 8.dp, bottom = 36.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/** Circular pin in the theme primary color (the default osmdroid icon clashes). */
private fun pin(context: Context, fill: Int, border: Int): LayerDrawable {
    val dp = context.resources.displayMetrics.density
    val outer = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fill)
        setStroke((3 * dp).toInt(), border)
        setSize((28 * dp).toInt(), (28 * dp).toInt())
    }
    val center = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(border)
    }
    val inset = (10 * dp).toInt()
    return LayerDrawable(arrayOf(outer, center)).apply {
        setLayerInset(1, inset, inset, inset, inset)
    }
}

/**
 * "You are here": blue dot with a white ring and a translucent halo, the symbol everybody recognizes from map apps.
 * Fixed blue (not from the theme) so it is not confused with the price points, which are green, neutral and red.
 */
internal fun locationMarker(context: Context): LayerDrawable {
    val dp = context.resources.displayMetrics.density
    val blueColor = 0xFF1A73E8.toInt()
    val halo = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(0x331A73E8)
        setStroke((1 * dp).toInt(), 0x661A73E8)
        setSize((34 * dp).toInt(), (34 * dp).toInt())
    }
    val ring = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(android.graphics.Color.WHITE)
    }
    val center = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(blueColor)
    }
    return LayerDrawable(arrayOf(halo, ring, center)).apply {
        setLayerInset(1, (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt())
        setLayerInset(2, (11 * dp).toInt(), (11 * dp).toInt(), (11 * dp).toInt(), (11 * dp).toInt())
    }
}

/** If the user is closer than this, the map frames both points; otherwise only the station. */
private const val FRAME_ALL_KM = 5.0
