package com.example.gasolineras.core.platform

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.gasolineras.core.theme.LocalDarkTheme
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.map_attribution
import com.example.gasolineras.resources.map_attribution_route
import com.example.gasolineras.resources.map_my_location
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.osmdroid.api.IGeoPoint
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.simplefastpoint.SimpleFastPointOverlay
import org.osmdroid.views.overlay.simplefastpoint.SimpleFastPointOverlayOptions
import org.osmdroid.views.overlay.simplefastpoint.SimplePointTheme
import org.osmdroid.views.overlay.simplefastpoint.StyledLabelledGeoPoint

/** Width reserved on each side for the controls: 56 dp FAB + 16 dp margin + some air. */
private const val CONTROLS_MARGIN_DP = 88

/** From this zoom the price pills are shown (before they would be a soup of numbers). */
internal const val LABELS_ZOOM = 12

/**
 * Tells user gestures apart from movements made by code (which also emit scroll/zoom). [byUser] is set when the map
 * is touched and cleared right before each movement by code; after a gesture it stays on so long flings count too.
 */
/** The dots of one price level: [indexes] are their positions in the full list of points. */
private class LevelLayer(val indexes: List<Int>, val halo: SimpleFastPointOverlay, val dots: SimpleFastPointOverlay)

/** Level layers from bottom to top: the cheap dots are drawn last, over the rest. */
private val DRAW_ORDER = listOf(PriceLevel.EXPENSIVE, PriceLevel.NORMAL, PriceLevel.CHEAP)

/** How much a selected dot grows over its level's radius, in dp. */
private const val SELECTED_EXTRA_DP = 4.5f

private class CameraControl {
    var byUser = false
}

/**
 * Expands the box around its center: latitude by [latScale] and longitude by [lonScale]. The visible gap only clips
 * vertically, so the width does not need the same margin.
 */
private fun BoundingBox.expanded(latScale: Float, lonScale: Float): BoundingBox {
    val ts = MapView.getTileSystem()
    val lat = centerLatitude
    val lon = centerLongitude
    val averageLat = latitudeSpan / 2 * latScale
    val averageLon = longitudeSpanWithDateLine / 2 * lonScale
    return BoundingBox(
        ts.cleanLatitude(lat + averageLat), ts.cleanLongitude(lon + averageLon),
        ts.cleanLatitude(lat - averageLat), ts.cleanLongitude(lon - averageLon)
    )
}

/**
 * Many stations with SimpleFastPointOverlay: draws directly on the canvas and groups by cells, so it handles all of
 * Spain (~12,000 points) without osmdroid Markers, which do not scale. Each point has a light halo underneath so it
 * stands out on the map.
 */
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
    val context = LocalContext.current
    val dp = context.resources.displayMetrics.density
    val dark = LocalDarkTheme.current
    val colors = LocalPriceColors.current
    val cheapColor = colors.cheap.toArgb()
    val expensiveColor = colors.expensive.toArgb()
    val normalColor = MaterialTheme.colorScheme.secondary.toArgb()
    val haloColor = MaterialTheme.colorScheme.surface.toArgb()
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    // Pills: container colors (the same as the card pill), lighter and more legible than the points, which are
    // saturated so they look small.
    val cheapPill = colors.cheapContainer.toArgb()
    val normalPill = MaterialTheme.colorScheme.surfaceContainerHighest.toArgb()
    val expensivePill = colors.expensiveContainer.toArgb()
    val routeColor = MaterialTheme.colorScheme.primary.toArgb()
    val onTap by rememberUpdatedState(onPointClick)
    val currentSelected by rememberUpdatedState(selectedItem)

    val mapView = remember {
        configureOsmdroid(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setTileSource(IgnTiles)
            isTilesScaledToDpi = true
            minZoomLevel = 5.0
            // Center of the peninsula until the first framing arrives.
            controller.setZoom(6.0)
            controller.setCenter(GeoPoint(40.2, -3.7))
        }
    }

    val control = remember { CameraControl() }
    val onCamera by rememberUpdatedState(onCameraMovedByUser)
    val currentUser by rememberUpdatedState(user)

    DisposableEffect(mapView) {
        @SuppressLint("ClickableViewAccessibility")
        val touch = View.OnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE) {
                control.byUser = true
            }
            false // does not consume: osmdroid keeps handling the gesture
        }
        mapView.setOnTouchListener(touch)
        val listener = DelayedMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = notify()
            override fun onZoom(event: ZoomEvent?): Boolean = notify()
            private fun notify(): Boolean {
                if (control.byUser) {
                    // currentCenter = fromPixels(getScreenCenterX/Y), which includes the offset: the center of the
                    // gap. mapCenter would be the center of the view (fromPixels(w/2, h/2)).
                    val c = mapView.projection.currentCenter
                    onCamera(GeoCoordinate(c.latitude, c.longitude))
                }
                return false
            }
        }, 400)
        mapView.addMapListener(listener)
        onDispose {
            mapView.removeMapListener(listener)
            mapView.setOnTouchListener(null)
        }
    }

    // --- visible gap between the header and the sheet
    val density = LocalDensity.current
    val upperPx = with(density) { contentPadding.calculateTopPadding().roundToPx() }
    val lowerPx = with(density) { contentPadding.calculateBottomPadding().roundToPx() }
    val gap by rememberUpdatedState(upperPx to lowerPx)
    // The map "center" becomes the center of the gap. In osmdroid, Projection.getScreenCenterY() = height/2 +
    // mMapCenterOffsetY and that is where the expected center is painted (Y grows downwards). The center of the gap
    // is (top + height - bottom)/2 = height/2 + (top - bottom)/2: with the sheet covering more than the header the
    // offset is negative and the center goes up. zoomToBoundingBox and projection.currentCenter respect it.
    LaunchedEffect(upperPx, lowerPx) {
        val fresh = (upperPx - lowerPx) / 2
        if (fresh == mapView.mapCenterOffsetY) return@LaunchedEffect
        if (!mapView.isLayoutOccurred || mapView.height == 0) {
            mapView.setMapCenterOffset(0, fresh)
            return@LaunchedEffect
        }
        // Without compensation the content would jump (new - previous) px. The point that is NOW at the pixel that
        // will be the new center is taken and, with the new offset, centered on it: that point stays on the same
        // pixel and nothing moves on screen.
        val g = mapView.projection.fromPixels(mapView.width / 2, mapView.height / 2 + fresh)
        mapView.setMapCenterOffset(0, fresh)
        control.byUser = false
        // setCenter -> setExpectedCenter, which also resets the cached Projection.
        mapView.controller.setCenter(g)
    }
    /** The framing must fit in the gap, not in the whole view (only affects latitude). */
    fun gapScale(): Float {
        val h = mapView.height.takeIf { it > 0 } ?: return 1f
        val (upper, inf) = gap
        val free = (h - upper - inf).coerceAtLeast(h / 4)
        return (h.toFloat() / free).coerceIn(1f, 4f)
    }
    /**
     * Horizontal margin for the floating controls: the FAB and the recenter button take ~72 dp on the right and,
     * without this, the framing left the station on the edge, under the FAB. CONTROLS_MARGIN_DP is reserved on each
     * side (symmetric: setMapCenterOffset only shifts vertically, so the horizontal center cannot be moved). The cap
     * avoids zooming out too far on narrow screens.
     */
    fun controlsScale(): Float {
        val w = mapView.width.takeIf { it > 0 } ?: return 1f
        val marginPx = CONTROLS_MARGIN_DP * dp
        val free = (w - 2 * marginPx).coerceAtLeast(w / 4f)
        return (w / free).coerceAtMost(2.5f)
    }

    LaunchedEffect(dark) {
        mapView.overlayManager.tilesOverlay.apply {
            setColorFilter(if (dark) DARK_FILTER else null)
            // Grid shown while tiles arrive: dark in dark mode (otherwise it flashes).
            loadingBackgroundColor = if (dark) DARK_LOADING_BACKGROUND else LIGHT_LOADING_BACKGROUND
            loadingLineColor = if (dark) DARK_LOADING_LINE else LIGHT_LOADING_LINE
        }
        mapView.invalidate()
    }

    // --- route
    val line = remember { Polyline(mapView).apply { infoWindow = null } }
    LaunchedEffect(route, routeColor) {
        mapView.overlays.remove(line)
        if (route.isNotEmpty()) {
            line.setPoints(route.map { GeoPoint(it.lat, it.lon) })
            line.outlinePaint.apply {
                color = routeColor
                strokeWidth = 6 * dp
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }
            mapView.overlays.add(0, line)
        }
        mapView.invalidate()
    }

    // --- stations
    val levelLayers = remember { mutableListOf<LevelLayer>() }
    // Pills with logo and price from LABELS_ZOOM; they go on top of the dot layers.
    val pillsLayer = remember { arrayOfNulls<PillLayer>(1) }
    // Official logos already cropped in a circle, per brand: read once and reused.
    val pinLogosCache = remember { java.util.concurrent.ConcurrentHashMap<String, Bitmap>() }
    LaunchedEffect(points, cheapColor, expensiveColor, normalColor, haloColor, textColor, cheapPill, normalPill, expensivePill) {
        // Before removing the old layers: while the PNGs are read the map keeps showing points.
        val pinLogos = loadPinLogos(points.mapTo(HashSet()) { it.brand }, dp, pinLogosCache)
        levelLayers.forEach { mapView.overlays.remove(it.halo); mapView.overlays.remove(it.dots) }
        levelLayers.clear()
        // remove() does not call onDetach: it is called by hand so the layer cancels its animator.
        pillsLayer[0]?.let { mapView.overlays.remove(it); it.onDetach(mapView) }
        if (points.isEmpty()) {
            pillsLayer[0] = null
            mapView.invalidate()
            return@LaunchedEffect
        }
        fun fill(color: Int) = Paint().apply {
            this.color = color
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val paints = mapOf(
            PriceLevel.CHEAP to fill(cheapColor),
            PriceLevel.NORMAL to fill(normalColor),
            PriceLevel.EXPENSIVE to fill(expensiveColor)
        )
        val text = Paint().apply {
            color = textColor
            textSize = 12 * dp
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
        val halo = fill(haloColor)
        // With many points they are grouped by cells (faster); with few all are drawn.
        val algorithm = if (points.size > 3000) {
            SimpleFastPointOverlayOptions.RenderingAlgorithm.MAXIMUM_OPTIMIZATION
        } else {
            SimpleFastPointOverlayOptions.RenderingAlgorithm.MEDIUM_OPTIMIZATION
        }
        val selectedStyle = Paint().apply {
            color = textColor
            style = Paint.Style.STROKE
            strokeWidth = 3 * dp
            isAntiAlias = true
        }
        // One halo and one dot layer per level (A-27): far out the size and the ring tell the level apart, not only
        // the color. The expensive ones go below and the cheap ones on top, the ones worth seeing.
        val built = DRAW_ORDER.mapNotNull { level ->
            val indexes = points.indices.filter { points[it].level == level }
            if (indexes.isEmpty()) return@mapNotNull null
            val style = markerStyleFor(level)
            val haloGeo = ArrayList<IGeoPoint>(indexes.size)
            val dotGeo = ArrayList<IGeoPoint>(indexes.size)
            indexes.forEach { i ->
                val p = points[i]
                haloGeo.add(StyledLabelledGeoPoint(p.lat, p.lon, null, halo, text))
                dotGeo.add(StyledLabelledGeoPoint(p.lat, p.lon, p.label, paints.getValue(level), text))
            }
            val haloLayer = SimpleFastPointOverlay(
                SimplePointTheme(haloGeo, false, true),
                SimpleFastPointOverlayOptions.getDefaultStyle()
                    .setAlgorithm(algorithm)
                    .setRadius((style.radiusDp + style.haloDp) * dp)
                    .setIsClickable(false)
                    .setSymbol(SimpleFastPointOverlayOptions.Shape.CIRCLE)
            )
            val dotLayer = SimpleFastPointOverlay(
                SimplePointTheme(dotGeo, true, true),
                SimpleFastPointOverlayOptions.getDefaultStyle()
                    .setAlgorithm(algorithm)
                    .setRadius(style.radiusDp * dp)
                    .setSelectedRadius((style.radiusDp + SELECTED_EXTRA_DP) * dp)
                    .setSelectedPointStyle(selectedStyle)
                    .setIsClickable(true)
                    .setSymbol(SimpleFastPointOverlayOptions.Shape.CIRCLE)
                    .setTextStyle(text)
                    // Prices are painted by PillsLayer: here they are never shown to avoid duplicating them.
                    .setMinZoomShowLabels(99)
                    .setLabelPolicy(SimpleFastPointOverlayOptions.LabelPolicy.DENSITY_THRESHOLD)
                    .setMaxNShownLabels(200)
            )
            // The layer's index is the position in its own level: back to the station through [indexes].
            dotLayer.setOnClickListener { _, index ->
                if (index != null) indexes.getOrNull(index)?.let { onTap(points[it].id) }
            }
            LevelLayer(indexes, haloLayer, dotLayer)
        }
        // osmdroid dispatches touches from the top layer to the bottom one (overlaysReversed): the pills see it first
        // and, if they miss, return false and it goes on to the dot layers.
        val pillPaints = mapOf(
            PriceLevel.CHEAP to fill(cheapPill),
            PriceLevel.NORMAL to fill(normalPill),
            PriceLevel.EXPENSIVE to fill(expensivePill)
        )
        val pills = PillLayer(points, pillPaints, textColor, dp, pinLogos) { onTap(it) }
        pills.select(currentSelected, mapView, animate = false)
        levelLayers.addAll(built)
        pillsLayer[0] = pills
        // Above the route, below the user: every halo first, so no ring covers a dot of another level.
        var at = if (line in mapView.overlays) 1 else 0
        built.forEach { mapView.overlays.add(at++, it.halo) }
        built.forEach { mapView.overlays.add(at++, it.dots) }
        mapView.overlays.add(at, pills)
        mapView.invalidate()
    }

    // The selection is only framed when the selection changes: not with every GPS reading nor if the gap changes (it
    // is read at the moment of framing). The wait lets the sheet settle (it changes anchor and measures the card); if
    // the selection changes earlier, it is cancelled.
    LaunchedEffect(selectedItem, points.isNotEmpty()) {
        val index = points.indexOfFirst { it.id == selectedItem }
        levelLayers.forEach { it.dots.setSelectedPoint(it.indexes.indexOf(index).takeIf { i -> i >= 0 }) }
        pillsLayer[0]?.select(selectedItem, mapView)
        if (index < 0) {
            mapView.invalidate()
            return@LaunchedEffect
        }
        delay(150)
        val p = points[index]
        val stationPoint = GeoPoint(p.lat, p.lon)
        val frame = {
            // animateTo does not cancel the previous animator: without this they would fight.
            mapView.controller.stopAnimation(false)
            control.byUser = false
            val u = currentUser
            if (u != null) {
                val box = BoundingBox.fromGeoPoints(listOf(stationPoint, GeoPoint(u.first, u.second)))
                    .expanded(1.4f * gapScale(), (1.4f * controlsScale()).coerceAtMost(2.5f))
                mapView.zoomToBoundingBox(box, true, 0, 16.0, null)
            } else {
                mapView.controller.animateTo(stationPoint, 15.5, null)
            }
            mapView.invalidate()
        }
        if (mapView.width > 0) frame() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> frame() }
    }

    // --- user
    val myLocation = stringResource(Res.string.map_my_location)
    val userMarker = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
            title = myLocation
        }
    }
    LaunchedEffect(user) {
        mapView.overlays.remove(userMarker)
        if (user != null) {
            userMarker.icon = locationMarker(context)
            userMarker.position = GeoPoint(user.first, user.second)
            mapView.overlays.add(userMarker)
        }
        mapView.invalidate()
    }

    /**
     * Frames [geo] in the visible gap (a single point: zoom 14). Used by the initial framing and the one for search
     * results; [animated] only in the latter, which the user asks for.
     */
    fun frame(geo: List<GeoPoint>, animated: Boolean) {
        if (geo.isEmpty()) return
        val move = {
            mapView.controller.stopAnimation(false)
            control.byUser = false
            if (geo.size == 1) {
                if (animated) {
                    mapView.controller.animateTo(geo.single(), 14.0, null)
                } else {
                    mapView.controller.setZoom(14.0)
                    mapView.controller.setCenter(geo.single())
                }
            } else {
                val box = BoundingBox.fromGeoPoints(geo)
                    .expanded(1.25f * gapScale(), (1.25f * controlsScale()).coerceAtMost(2.5f))
                if (animated) {
                    mapView.zoomToBoundingBox(box, true, 0, 15.0, null)
                } else {
                    mapView.zoomToBoundingBox(box, false)
                    mapView.controller.setZoom(mapView.zoomLevelDouble.coerceAtMost(15.0))
                }
            }
            mapView.invalidate()
        }
        if (mapView.width > 0) move() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> move() }
    }

    // --- framing: the route if there is one; otherwise all the points and the user.
    LaunchedEffect(framingKey) {
        val geo = if (route.isNotEmpty()) {
            route.map { GeoPoint(it.lat, it.lon) }
        } else {
            points.map { GeoPoint(it.lat, it.lon) } + listOfNotNull(user?.let { GeoPoint(it.first, it.second) })
        }
        frame(geo, animated = false)
    }

    // --- on-demand movements: recenter, go to a place or frame the results of a search.
    // The last handled request is remembered: on recomposition or recreation it does not move again.
    var requestHandled by remember { mutableIntStateOf(cameraRequest?.id ?: 0) }
    LaunchedEffect(cameraRequest?.id) {
        val p = cameraRequest ?: return@LaunchedEffect
        if (p.id == requestHandled) return@LaunchedEffect
        requestHandled = p.id
        when {
            // Only the points: with the user included, searching another city would zoom out to half of Spain.
            p.framePoints -> frame(points.map { GeoPoint(it.lat, it.lon) }, animated = true)
            p.point != null -> {
                mapView.controller.stopAnimation(false)
                control.byUser = false
                mapView.controller.animateTo(GeoPoint(p.point.lat, p.point.lon), 12.5, null)
            }
            else -> {
                val u = currentUser ?: return@LaunchedEffect
                mapView.controller.stopAnimation(false)
                control.byUser = false
                // Without zooming out if the user was already closer.
                mapView.controller.animateTo(GeoPoint(u.first, u.second), maxOf(mapView.zoomLevelDouble, 14.5), null)
            }
        }
    }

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

    // Without clipping, the native view paints outside its gap (behind the route list). Attribution at the bottom
    // left, right above the sheet edge (like Google Maps): at the top right it collided with the "Search this area"
    // pill.
    Box(modifier.clipToBounds()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Text(
            stringResource(if (route.isEmpty()) Res.string.map_attribution else Res.string.map_attribution_route),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(contentPadding)
                .padding(8.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
