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
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.utils.GeoCoordinate
import kotlinx.coroutines.delay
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

/** Ancho reservado a cada lado para los controles: FAB de 56 dp + 16 dp de margen + algo de aire. */
private const val CONTROLS_MARGIN_DP = 88

/** A partir de este zoom se ven las píldoras con precio (antes serian una sopa de numeros). */
internal const val LABELS_ZOOM = 12

/**
 * Distingue gestos del usuario de los movimientos hechos por código (que también emiten scroll/zoom).
 * [porUsuario] se activa al tocar el mapa y se apaga justo antes de cada movimiento por código; tras
 * un gesto se queda activo para que los flings largos también cuenten.
 */
private class CameraControl {
    var byUser = false
}

/**
 * Amplía la caja alrededor de su centro: la latitud por [escalaLat] y la longitud por [escalaLon].
 * El hueco visible solo recorta en vertical, así que el ancho no necesita el mismo margen.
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
 * Muchas gasolineras con SimpleFastPointOverlay: dibuja directamente en el canvas y agrupa por
 * celdas, asi aguanta toda Espana (~12.000 puntos) sin los Marker de osmdroid, que no escalan.
 * Cada punto lleva un halo claro debajo para que se distinga sobre el mapa.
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
    // Píldoras: colores de contenedor (los mismos que la píldora de la tarjeta), más claros y legibles
    // que los de los puntos, que van saturados para verse pequeños.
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
            // Centro de la peninsula hasta que llegue el primer encuadre.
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
            false // no consume: osmdroid sigue gestionando el gesto
        }
        mapView.setOnTouchListener(touch)
        val listener = DelayedMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = notify()
            override fun onZoom(event: ZoomEvent?): Boolean = notify()
            private fun notify(): Boolean {
                if (control.byUser) {
                    // currentCenter = fromPixels(getScreenCenterX/Y), que incluye el offset: el centro
                    // del hueco. mapCenter seria el centro de la vista (fromPixels(w/2, h/2)).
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

    // --- hueco visible entre la cabecera y el sheet
    val density = LocalDensity.current
    val upperPx = with(density) { contentPadding.calculateTopPadding().roundToPx() }
    val lowerPx = with(density) { contentPadding.calculateBottomPadding().roundToPx() }
    val gap by rememberUpdatedState(upperPx to lowerPx)
    // El "centro" del mapa pasa a ser el centro del hueco. En osmdroid, Projection.getScreenCenterY()
    // = alto/2 + mMapCenterOffsetY y ahi se pinta el centro esperado (Y crece hacia abajo). El centro
    // del hueco es (sup + alto - inf)/2 = alto/2 + (sup - inf)/2: con el sheet tapando mas que la
    // cabecera el offset es negativo y el centro sube. zoomToBoundingBox y projection.currentCenter
    // lo respetan.
    LaunchedEffect(upperPx, lowerPx) {
        val fresh = (upperPx - lowerPx) / 2
        if (fresh == mapView.mapCenterOffsetY) return@LaunchedEffect
        if (!mapView.isLayoutOccurred || mapView.height == 0) {
            mapView.setMapCenterOffset(0, fresh)
            return@LaunchedEffect
        }
        // Sin compensar, el contenido saltaria (nuevo - anterior) px. Se toma el punto que hay AHORA
        // en el pixel que sera el nuevo centro y, con el offset nuevo, se centra en el: ese punto
        // sigue en el mismo pixel y nada se mueve en pantalla.
        val g = mapView.projection.fromPixels(mapView.width / 2, mapView.height / 2 + fresh)
        mapView.setMapCenterOffset(0, fresh)
        control.byUser = false
        // setCenter -> setExpectedCenter, que ademas resetea la Projection cacheada.
        mapView.controller.setCenter(g)
    }
    /** El encuadre debe caber en el hueco, no en toda la vista (solo afecta a la latitud). */
    fun gapScale(): Float {
        val h = mapView.height.takeIf { it > 0 } ?: return 1f
        val (upper, inf) = gap
        val free = (h - upper - inf).coerceAtLeast(h / 4)
        return (h.toFloat() / free).coerceIn(1f, 4f)
    }
    /**
     * Margen horizontal para los controles flotantes: el FAB y el botón de recentrar ocupan ~72 dp a
     * la derecha y, sin esto, el encuadre dejaba la estación en el borde, debajo del FAB. Se reserva
     * MARGEN_CONTROLES_DP a cada lado (simétrico: setMapCenterOffset solo desplaza en vertical, así
     * que el centro horizontal no se puede correr). El tope evita alejar de más en pantallas estrechas.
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
            // Cuadricula que se ve mientras llegan las teselas: oscura en modo oscuro (si no, destella).
            loadingBackgroundColor = if (dark) DARK_LOADING_BACKGROUND else LIGHT_LOADING_BACKGROUND
            loadingLineColor = if (dark) DARK_LOADING_LINE else LIGHT_LOADING_LINE
        }
        mapView.invalidate()
    }

    // --- ruta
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

    // --- gasolineras
    val layers = remember { arrayOfNulls<SimpleFastPointOverlay>(2) }
    // Píldoras con logo y precio desde ZOOM_ETIQUETAS; van encima de capaPuntos.
    val pillsLayer = remember { arrayOfNulls<PillLayer>(1) }
    // Logos oficiales ya recortados en círculo, por marca: se leen una vez y se reutilizan.
    val pinLogosCache = remember { java.util.concurrent.ConcurrentHashMap<String, Bitmap>() }
    LaunchedEffect(points, cheapColor, expensiveColor, normalColor, haloColor, textColor, cheapPill, normalPill, expensivePill) {
        // Antes de quitar las capas viejas: mientras se leen los PNG el mapa sigue mostrando puntos.
        val pinLogos = loadPinLogos(points.mapTo(HashSet()) { it.brand }, dp, pinLogosCache)
        layers.forEach { mapView.overlays.remove(it) }
        // remove() no llama a onDetach: se avisa a mano para que la capa cancele su animador.
        pillsLayer[0]?.let { mapView.overlays.remove(it); it.onDetach(mapView) }
        if (points.isEmpty()) {
            layers.fill(null)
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

        val haloGeo = ArrayList<IGeoPoint>(points.size)
        val geoPoints = ArrayList<IGeoPoint>(points.size)
        points.forEach { p ->
            haloGeo.add(StyledLabelledGeoPoint(p.lat, p.lon, null, halo, text))
            geoPoints.add(StyledLabelledGeoPoint(p.lat, p.lon, p.label, paints.getValue(p.level), text))
        }
        // Con muchos puntos se agrupan por celdas (mas rapido); con pocos se dibujan todos.
        val algorithm = if (points.size > 3000) {
            SimpleFastPointOverlayOptions.RenderingAlgorithm.MAXIMUM_OPTIMIZATION
        } else {
            SimpleFastPointOverlayOptions.RenderingAlgorithm.MEDIUM_OPTIMIZATION
        }
        val haloLayer = SimpleFastPointOverlay(
            SimplePointTheme(haloGeo, false, true),
            SimpleFastPointOverlayOptions.getDefaultStyle()
                .setAlgorithm(algorithm)
                .setRadius(9 * dp)
                .setIsClickable(false)
                .setSymbol(SimpleFastPointOverlayOptions.Shape.CIRCLE)
        )
        val pointsLayer = SimpleFastPointOverlay(
            SimplePointTheme(geoPoints, true, true),
            SimpleFastPointOverlayOptions.getDefaultStyle()
                .setAlgorithm(algorithm)
                .setRadius(6.5f * dp)
                .setSelectedRadius(11 * dp)
                .setSelectedPointStyle(
                    Paint().apply {
                        color = textColor
                        style = Paint.Style.STROKE
                        strokeWidth = 3 * dp
                        isAntiAlias = true
                    }
                )
                .setIsClickable(true)
                .setSymbol(SimpleFastPointOverlayOptions.Shape.CIRCLE)
                .setTextStyle(text)
                // Los precios los pinta CapaPildoras: aquí no se muestran nunca para no duplicarlos.
                .setMinZoomShowLabels(99)
                .setLabelPolicy(SimpleFastPointOverlayOptions.LabelPolicy.DENSITY_THRESHOLD)
                .setMaxNShownLabels(200)
        )
        pointsLayer.setOnClickListener { _, index ->
            if (index != null) points.getOrNull(index)?.let { onTap(it.id) }
        }
        // osmdroid reparte los toques de la capa superior a la inferior (overlaysReversed): las
        // píldoras lo ven primero y, si no aciertan, devuelven false y sigue a capaPuntos.
        val pillPaints = mapOf(
            PriceLevel.CHEAP to fill(cheapPill),
            PriceLevel.NORMAL to fill(normalPill),
            PriceLevel.EXPENSIVE to fill(expensivePill)
        )
        val pills = PillLayer(points, pillPaints, textColor, dp, pinLogos) { onTap(it) }
        pills.select(currentSelected, mapView, animate = false)
        layers[0] = haloLayer
        layers[1] = pointsLayer
        pillsLayer[0] = pills
        // Por encima de la ruta, por debajo del usuario.
        val base = if (line in mapView.overlays) 1 else 0
        mapView.overlays.add(base, haloLayer)
        mapView.overlays.add(base + 1, pointsLayer)
        mapView.overlays.add(base + 2, pills)
        mapView.invalidate()
    }

    // La seleccion solo se encuadra al cambiar la seleccion: ni con cada lectura del GPS ni si cambia
    // el hueco (que se lee en el momento de encuadrar). La espera deja asentarse el sheet (cambia de
    // anclaje y mide la tarjeta); si la seleccion cambia antes, se cancela.
    LaunchedEffect(selectedItem, points.isNotEmpty()) {
        val index = points.indexOfFirst { it.id == selectedItem }
        layers[1]?.setSelectedPoint(index.takeIf { it >= 0 })
        pillsLayer[0]?.select(selectedItem, mapView)
        if (index < 0) {
            mapView.invalidate()
            return@LaunchedEffect
        }
        delay(150)
        val p = points[index]
        val stationPoint = GeoPoint(p.lat, p.lon)
        val frame = {
            // animateTo no cancela el animador anterior: sin esto se pelearian.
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

    // --- usuario
    val userMarker = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
            title = "Tu ubicación"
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
     * Encuadra [geo] en el hueco visible (un solo punto: zoom 14). Lo usan el encuadre inicial y el
     * de los resultados de una búsqueda; [animado] solo en este último, que lo pide el usuario.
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

    // --- encuadre: la ruta si la hay; si no, todos los puntos y el usuario.
    LaunchedEffect(framingKey) {
        val geo = if (route.isNotEmpty()) {
            route.map { GeoPoint(it.lat, it.lon) }
        } else {
            points.map { GeoPoint(it.lat, it.lon) } + listOfNotNull(user?.let { GeoPoint(it.first, it.second) })
        }
        frame(geo, animated = false)
    }

    // --- movimientos a petición: recentrar, ir a un lugar o encuadrar los resultados de una búsqueda.
    // Se recuerda la ultima peticion atendida: al recomponer o recrear no se vuelve a mover.
    var requestHandled by remember { mutableIntStateOf(cameraRequest?.id ?: 0) }
    LaunchedEffect(cameraRequest?.id) {
        val p = cameraRequest ?: return@LaunchedEffect
        if (p.id == requestHandled) return@LaunchedEffect
        requestHandled = p.id
        when {
            // Solo los puntos: con el usuario, buscar otra ciudad alejaría hasta media España.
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
                // Sin alejar si el usuario ya estaba mas cerca.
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

    // Sin recorte, la vista nativa pinta fuera de su hueco (por detras de la lista de la ruta).
    // Atribucion abajo a la izquierda, justo sobre el borde del sheet (como Google Maps): arriba a la
    // derecha chocaba con la pildora "Buscar en esta zona".
    Box(modifier.clipToBounds()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Text(
            if (route.isEmpty()) "© IGN España (CC BY 4.0)"
            else "© IGN España · Ruta © OpenStreetMap (OSRM)",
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
