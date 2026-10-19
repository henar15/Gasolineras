package com.example.gasolineras.platform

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
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import com.example.gasolineras.ui.theme.LocalTemaOscuro
import org.osmdroid.api.IGeoPoint
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import kotlinx.coroutines.delay
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.simplefastpoint.SimpleFastPointOverlay
import org.osmdroid.views.overlay.simplefastpoint.SimpleFastPointOverlayOptions
import org.osmdroid.views.overlay.simplefastpoint.SimplePointTheme
import org.osmdroid.views.overlay.simplefastpoint.StyledLabelledGeoPoint

/** Ancho reservado a cada lado para los controles: FAB de 56 dp + 16 dp de margen + algo de aire. */
private const val MARGEN_CONTROLES_DP = 88

/** A partir de este zoom se ven las píldoras con precio (antes serian una sopa de numeros). */
internal const val ZOOM_ETIQUETAS = 12

/**
 * Distingue gestos del usuario de los movimientos hechos por código (que también emiten scroll/zoom).
 * [porUsuario] se activa al tocar el mapa y se apaga justo antes de cada movimiento por código; tras
 * un gesto se queda activo para que los flings largos también cuenten.
 */
private class ControlCamara {
    var porUsuario = false
}

/**
 * Amplía la caja alrededor de su centro: la latitud por [escalaLat] y la longitud por [escalaLon].
 * El hueco visible solo recorta en vertical, así que el ancho no necesita el mismo margen.
 */
private fun BoundingBox.ampliada(escalaLat: Float, escalaLon: Float): BoundingBox {
    val ts = MapView.getTileSystem()
    val lat = centerLatitude
    val lon = centerLongitude
    val mediaLat = latitudeSpan / 2 * escalaLat
    val mediaLon = longitudeSpanWithDateLine / 2 * escalaLon
    return BoundingBox(
        ts.cleanLatitude(lat + mediaLat), ts.cleanLongitude(lon + mediaLon),
        ts.cleanLatitude(lat - mediaLat), ts.cleanLongitude(lon - mediaLon)
    )
}

/**
 * Muchas gasolineras con SimpleFastPointOverlay: dibuja directamente en el canvas y agrupa por
 * celdas, asi aguanta toda Espana (~12.000 puntos) sin los Marker de osmdroid, que no escalan.
 * Cada punto lleva un halo claro debajo para que se distinga sobre el mapa.
 */
@Composable
actual fun MapaGasolineras(
    puntos: List<PuntoMapa>,
    usuario: Pair<Double, Double>?,
    ruta: List<PuntoGeo>,
    seleccionado: String?,
    onPuntoClick: (String) -> Unit,
    claveEncuadre: Any?,
    contentPadding: PaddingValues,
    onCamaraMovidaPorUsuario: (PuntoGeo) -> Unit,
    peticionCamara: PeticionCamara?,
    modifier: Modifier
) {
    val context = LocalContext.current
    val dp = context.resources.displayMetrics.density
    val oscuro = LocalTemaOscuro.current
    val colores = LocalColoresPrecio.current
    val colorBarato = colores.barato.toArgb()
    val colorCaro = colores.caro.toArgb()
    val colorNormal = MaterialTheme.colorScheme.secondary.toArgb()
    val colorHalo = MaterialTheme.colorScheme.surface.toArgb()
    val colorTexto = MaterialTheme.colorScheme.onSurface.toArgb()
    // Píldoras: colores de contenedor (los mismos que la píldora de la tarjeta), más claros y legibles
    // que los de los puntos, que van saturados para verse pequeños.
    val pildoraBarato = colores.baratoContainer.toArgb()
    val pildoraNormal = MaterialTheme.colorScheme.surfaceContainerHighest.toArgb()
    val pildoraCaro = colores.caroContainer.toArgb()
    val colorRuta = MaterialTheme.colorScheme.primary.toArgb()
    val alClick by rememberUpdatedState(onPuntoClick)
    val seleccionadoActual by rememberUpdatedState(seleccionado)

    val mapView = remember {
        configurarOsmdroid(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setTileSource(TeselasIgn)
            isTilesScaledToDpi = true
            minZoomLevel = 5.0
            // Centro de la peninsula hasta que llegue el primer encuadre.
            controller.setZoom(6.0)
            controller.setCenter(GeoPoint(40.2, -3.7))
        }
    }

    val control = remember { ControlCamara() }
    val onCamara by rememberUpdatedState(onCamaraMovidaPorUsuario)
    val usuarioActual by rememberUpdatedState(usuario)

    DisposableEffect(mapView) {
        @SuppressLint("ClickableViewAccessibility")
        val tactil = View.OnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE) {
                control.porUsuario = true
            }
            false // no consume: osmdroid sigue gestionando el gesto
        }
        mapView.setOnTouchListener(tactil)
        val oyente = DelayedMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = avisar()
            override fun onZoom(event: ZoomEvent?): Boolean = avisar()
            private fun avisar(): Boolean {
                if (control.porUsuario) {
                    // currentCenter = fromPixels(getScreenCenterX/Y), que incluye el offset: el centro
                    // del hueco. mapCenter seria el centro de la vista (fromPixels(w/2, h/2)).
                    val c = mapView.projection.currentCenter
                    onCamara(PuntoGeo(c.latitude, c.longitude))
                }
                return false
            }
        }, 400)
        mapView.addMapListener(oyente)
        onDispose {
            mapView.removeMapListener(oyente)
            mapView.setOnTouchListener(null)
        }
    }

    // --- hueco visible entre la cabecera y el sheet
    val density = LocalDensity.current
    val supPx = with(density) { contentPadding.calculateTopPadding().roundToPx() }
    val infPx = with(density) { contentPadding.calculateBottomPadding().roundToPx() }
    val hueco by rememberUpdatedState(supPx to infPx)
    // El "centro" del mapa pasa a ser el centro del hueco. En osmdroid, Projection.getScreenCenterY()
    // = alto/2 + mMapCenterOffsetY y ahi se pinta el centro esperado (Y crece hacia abajo). El centro
    // del hueco es (sup + alto - inf)/2 = alto/2 + (sup - inf)/2: con el sheet tapando mas que la
    // cabecera el offset es negativo y el centro sube. zoomToBoundingBox y projection.currentCenter
    // lo respetan.
    LaunchedEffect(supPx, infPx) {
        val nuevo = (supPx - infPx) / 2
        if (nuevo == mapView.mapCenterOffsetY) return@LaunchedEffect
        if (!mapView.isLayoutOccurred || mapView.height == 0) {
            mapView.setMapCenterOffset(0, nuevo)
            return@LaunchedEffect
        }
        // Sin compensar, el contenido saltaria (nuevo - anterior) px. Se toma el punto que hay AHORA
        // en el pixel que sera el nuevo centro y, con el offset nuevo, se centra en el: ese punto
        // sigue en el mismo pixel y nada se mueve en pantalla.
        val g = mapView.projection.fromPixels(mapView.width / 2, mapView.height / 2 + nuevo)
        mapView.setMapCenterOffset(0, nuevo)
        control.porUsuario = false
        // setCenter -> setExpectedCenter, que ademas resetea la Projection cacheada.
        mapView.controller.setCenter(g)
    }
    /** El encuadre debe caber en el hueco, no en toda la vista (solo afecta a la latitud). */
    fun escalaHueco(): Float {
        val h = mapView.height.takeIf { it > 0 } ?: return 1f
        val (sup, inf) = hueco
        val libre = (h - sup - inf).coerceAtLeast(h / 4)
        return (h.toFloat() / libre).coerceIn(1f, 4f)
    }
    /**
     * Margen horizontal para los controles flotantes: el FAB y el botón de recentrar ocupan ~72 dp a
     * la derecha y, sin esto, el encuadre dejaba la estación en el borde, debajo del FAB. Se reserva
     * MARGEN_CONTROLES_DP a cada lado (simétrico: setMapCenterOffset solo desplaza en vertical, así
     * que el centro horizontal no se puede correr). El tope evita alejar de más en pantallas estrechas.
     */
    fun escalaControles(): Float {
        val w = mapView.width.takeIf { it > 0 } ?: return 1f
        val margenPx = MARGEN_CONTROLES_DP * dp
        val libre = (w - 2 * margenPx).coerceAtLeast(w / 4f)
        return (w / libre).coerceAtMost(2.5f)
    }

    LaunchedEffect(oscuro) {
        mapView.overlayManager.tilesOverlay.apply {
            setColorFilter(if (oscuro) FILTRO_OSCURO else null)
            // Cuadricula que se ve mientras llegan las teselas: oscura en modo oscuro (si no, destella).
            loadingBackgroundColor = if (oscuro) FONDO_CARGA_OSCURO else FONDO_CARGA_CLARO
            loadingLineColor = if (oscuro) LINEA_CARGA_OSCURO else LINEA_CARGA_CLARO
        }
        mapView.invalidate()
    }

    // --- ruta
    val linea = remember { Polyline(mapView).apply { infoWindow = null } }
    LaunchedEffect(ruta, colorRuta) {
        mapView.overlays.remove(linea)
        if (ruta.isNotEmpty()) {
            linea.setPoints(ruta.map { GeoPoint(it.lat, it.lon) })
            linea.outlinePaint.apply {
                color = colorRuta
                strokeWidth = 6 * dp
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }
            mapView.overlays.add(0, linea)
        }
        mapView.invalidate()
    }

    // --- gasolineras
    val capas = remember { arrayOfNulls<SimpleFastPointOverlay>(2) }
    // Píldoras con logo y precio desde ZOOM_ETIQUETAS; van encima de capaPuntos.
    val capaPildoras = remember { arrayOfNulls<CapaPildoras>(1) }
    // Logos oficiales ya recortados en círculo, por marca: se leen una vez y se reutilizan.
    val cacheLogosPines = remember { java.util.concurrent.ConcurrentHashMap<String, Bitmap>() }
    LaunchedEffect(puntos, colorBarato, colorCaro, colorNormal, colorHalo, colorTexto, pildoraBarato, pildoraNormal, pildoraCaro) {
        // Antes de quitar las capas viejas: mientras se leen los PNG el mapa sigue mostrando puntos.
        val logosPines = cargarLogosPines(puntos.mapTo(HashSet()) { it.marca }, dp, cacheLogosPines)
        capas.forEach { mapView.overlays.remove(it) }
        // remove() no llama a onDetach: se avisa a mano para que la capa cancele su animador.
        capaPildoras[0]?.let { mapView.overlays.remove(it); it.onDetach(mapView) }
        if (puntos.isEmpty()) {
            capas.fill(null)
            capaPildoras[0] = null
            mapView.invalidate()
            return@LaunchedEffect
        }
        fun relleno(color: Int) = Paint().apply {
            this.color = color
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val pinturas = mapOf(
            NivelPrecio.BARATO to relleno(colorBarato),
            NivelPrecio.NORMAL to relleno(colorNormal),
            NivelPrecio.CARO to relleno(colorCaro)
        )
        val texto = Paint().apply {
            color = colorTexto
            textSize = 12 * dp
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
        val halo = relleno(colorHalo)

        val geoHalo = ArrayList<IGeoPoint>(puntos.size)
        val geoPuntos = ArrayList<IGeoPoint>(puntos.size)
        puntos.forEach { p ->
            geoHalo.add(StyledLabelledGeoPoint(p.lat, p.lon, null, halo, texto))
            geoPuntos.add(StyledLabelledGeoPoint(p.lat, p.lon, p.etiqueta, pinturas.getValue(p.nivel), texto))
        }
        // Con muchos puntos se agrupan por celdas (mas rapido); con pocos se dibujan todos.
        val algoritmo = if (puntos.size > 3000) {
            SimpleFastPointOverlayOptions.RenderingAlgorithm.MAXIMUM_OPTIMIZATION
        } else {
            SimpleFastPointOverlayOptions.RenderingAlgorithm.MEDIUM_OPTIMIZATION
        }
        val capaHalo = SimpleFastPointOverlay(
            SimplePointTheme(geoHalo, false, true),
            SimpleFastPointOverlayOptions.getDefaultStyle()
                .setAlgorithm(algoritmo)
                .setRadius(9 * dp)
                .setIsClickable(false)
                .setSymbol(SimpleFastPointOverlayOptions.Shape.CIRCLE)
        )
        val capaPuntos = SimpleFastPointOverlay(
            SimplePointTheme(geoPuntos, true, true),
            SimpleFastPointOverlayOptions.getDefaultStyle()
                .setAlgorithm(algoritmo)
                .setRadius(6.5f * dp)
                .setSelectedRadius(11 * dp)
                .setSelectedPointStyle(
                    Paint().apply {
                        color = colorTexto
                        style = Paint.Style.STROKE
                        strokeWidth = 3 * dp
                        isAntiAlias = true
                    }
                )
                .setIsClickable(true)
                .setSymbol(SimpleFastPointOverlayOptions.Shape.CIRCLE)
                .setTextStyle(texto)
                // Los precios los pinta CapaPildoras: aquí no se muestran nunca para no duplicarlos.
                .setMinZoomShowLabels(99)
                .setLabelPolicy(SimpleFastPointOverlayOptions.LabelPolicy.DENSITY_THRESHOLD)
                .setMaxNShownLabels(200)
        )
        capaPuntos.setOnClickListener { _, indice ->
            if (indice != null) puntos.getOrNull(indice)?.let { alClick(it.id) }
        }
        // osmdroid reparte los toques de la capa superior a la inferior (overlaysReversed): las
        // píldoras lo ven primero y, si no aciertan, devuelven false y sigue a capaPuntos.
        val pinturasPildora = mapOf(
            NivelPrecio.BARATO to relleno(pildoraBarato),
            NivelPrecio.NORMAL to relleno(pildoraNormal),
            NivelPrecio.CARO to relleno(pildoraCaro)
        )
        val pildoras = CapaPildoras(puntos, pinturasPildora, colorTexto, dp, logosPines) { alClick(it) }
        pildoras.seleccionar(seleccionadoActual, mapView, animar = false)
        capas[0] = capaHalo
        capas[1] = capaPuntos
        capaPildoras[0] = pildoras
        // Por encima de la ruta, por debajo del usuario.
        val base = if (linea in mapView.overlays) 1 else 0
        mapView.overlays.add(base, capaHalo)
        mapView.overlays.add(base + 1, capaPuntos)
        mapView.overlays.add(base + 2, pildoras)
        mapView.invalidate()
    }

    // La seleccion solo se encuadra al cambiar la seleccion: ni con cada lectura del GPS ni si cambia
    // el hueco (que se lee en el momento de encuadrar). La espera deja asentarse el sheet (cambia de
    // anclaje y mide la tarjeta); si la seleccion cambia antes, se cancela.
    LaunchedEffect(seleccionado, puntos.isNotEmpty()) {
        val indice = puntos.indexOfFirst { it.id == seleccionado }
        capas[1]?.setSelectedPoint(indice.takeIf { it >= 0 })
        capaPildoras[0]?.seleccionar(seleccionado, mapView)
        if (indice < 0) {
            mapView.invalidate()
            return@LaunchedEffect
        }
        delay(150)
        val p = puntos[indice]
        val ptEstacion = GeoPoint(p.lat, p.lon)
        val encuadrar = {
            // animateTo no cancela el animador anterior: sin esto se pelearian.
            mapView.controller.stopAnimation(false)
            control.porUsuario = false
            val u = usuarioActual
            if (u != null) {
                val box = BoundingBox.fromGeoPoints(listOf(ptEstacion, GeoPoint(u.first, u.second)))
                    .ampliada(1.4f * escalaHueco(), (1.4f * escalaControles()).coerceAtMost(2.5f))
                mapView.zoomToBoundingBox(box, true, 0, 16.0, null)
            } else {
                mapView.controller.animateTo(ptEstacion, 15.5, null)
            }
            mapView.invalidate()
        }
        if (mapView.width > 0) encuadrar() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> encuadrar() }
    }

    // --- usuario
    val marcadorUsuario = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
            title = "Tu ubicación"
        }
    }
    LaunchedEffect(usuario) {
        mapView.overlays.remove(marcadorUsuario)
        if (usuario != null) {
            marcadorUsuario.icon = marcadorUbicacion(context)
            marcadorUsuario.position = GeoPoint(usuario.first, usuario.second)
            mapView.overlays.add(marcadorUsuario)
        }
        mapView.invalidate()
    }

    /**
     * Encuadra [geo] en el hueco visible (un solo punto: zoom 14). Lo usan el encuadre inicial y el
     * de los resultados de una búsqueda; [animado] solo en este último, que lo pide el usuario.
     */
    fun encuadrar(geo: List<GeoPoint>, animado: Boolean) {
        if (geo.isEmpty()) return
        val mover = {
            mapView.controller.stopAnimation(false)
            control.porUsuario = false
            if (geo.size == 1) {
                if (animado) {
                    mapView.controller.animateTo(geo.single(), 14.0, null)
                } else {
                    mapView.controller.setZoom(14.0)
                    mapView.controller.setCenter(geo.single())
                }
            } else {
                val box = BoundingBox.fromGeoPoints(geo)
                    .ampliada(1.25f * escalaHueco(), (1.25f * escalaControles()).coerceAtMost(2.5f))
                if (animado) {
                    mapView.zoomToBoundingBox(box, true, 0, 15.0, null)
                } else {
                    mapView.zoomToBoundingBox(box, false)
                    mapView.controller.setZoom(mapView.zoomLevelDouble.coerceAtMost(15.0))
                }
            }
            mapView.invalidate()
        }
        if (mapView.width > 0) mover() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> mover() }
    }

    // --- encuadre: la ruta si la hay; si no, todos los puntos y el usuario.
    LaunchedEffect(claveEncuadre) {
        val geo = if (ruta.isNotEmpty()) {
            ruta.map { GeoPoint(it.lat, it.lon) }
        } else {
            puntos.map { GeoPoint(it.lat, it.lon) } + listOfNotNull(usuario?.let { GeoPoint(it.first, it.second) })
        }
        encuadrar(geo, animado = false)
    }

    // --- movimientos a petición: recentrar, ir a un lugar o encuadrar los resultados de una búsqueda.
    // Se recuerda la ultima peticion atendida: al recomponer o recrear no se vuelve a mover.
    var peticionAtendida by remember { mutableIntStateOf(peticionCamara?.id ?: 0) }
    LaunchedEffect(peticionCamara?.id) {
        val p = peticionCamara ?: return@LaunchedEffect
        if (p.id == peticionAtendida) return@LaunchedEffect
        peticionAtendida = p.id
        when {
            // Solo los puntos: con el usuario, buscar otra ciudad alejaría hasta media España.
            p.encuadrarPuntos -> encuadrar(puntos.map { GeoPoint(it.lat, it.lon) }, animado = true)
            p.punto != null -> {
                mapView.controller.stopAnimation(false)
                control.porUsuario = false
                mapView.controller.animateTo(GeoPoint(p.punto.lat, p.punto.lon), 12.5, null)
            }
            else -> {
                val u = usuarioActual ?: return@LaunchedEffect
                mapView.controller.stopAnimation(false)
                control.porUsuario = false
                // Sin alejar si el usuario ya estaba mas cerca.
                mapView.controller.animateTo(GeoPoint(u.first, u.second), maxOf(mapView.zoomLevelDouble, 14.5), null)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, evento ->
            when (evento) {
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
            if (ruta.isEmpty()) "© IGN España (CC BY 4.0)"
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
