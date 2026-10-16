package com.example.gasolineras.platform

import android.annotation.SuppressLint
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.simplefastpoint.SimpleFastPointOverlay
import org.osmdroid.views.overlay.simplefastpoint.SimpleFastPointOverlayOptions
import org.osmdroid.views.overlay.simplefastpoint.SimplePointTheme
import org.osmdroid.views.overlay.simplefastpoint.StyledLabelledGeoPoint

/** A partir de este zoom se ven los precios junto a los puntos (antes serian una sopa de numeros). */
private const val ZOOM_ETIQUETAS = 12

/** Distingue gestos del usuario de los encuadres hechos por código (que también emiten scroll/zoom). */
private class ControlCamara {
    var ultimoToque = 0L
    var ignorarHasta = 0L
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
    peticionCentrarUsuario: Int,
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
    val colorRuta = MaterialTheme.colorScheme.primary.toArgb()
    val alClick by rememberUpdatedState(onPuntoClick)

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
        val tactil = View.OnTouchListener { _, _ ->
            control.ultimoToque = SystemClock.uptimeMillis()
            false // no consume: osmdroid sigue gestionando el gesto
        }
        mapView.setOnTouchListener(tactil)
        val oyente = DelayedMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = avisar()
            override fun onZoom(event: ZoomEvent?): Boolean = avisar()
            private fun avisar(): Boolean {
                val ahora = SystemClock.uptimeMillis()
                if (ahora - control.ultimoToque < 3_000 && ahora > control.ignorarHasta) {
                    val c = mapView.mapCenter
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
    // El "centro" del mapa pasa a ser el centro del hueco. En osmdroid, Projection.getScreenCenterY()
    // = alto/2 + mMapCenterOffsetY y ahi se pinta mapCenter (y Y crece hacia abajo). El centro del hueco
    // es (sup + alto - inf)/2 = alto/2 + (sup - inf)/2: con el sheet tapando mas que la cabecera el
    // offset es negativo y el centro sube. zoomToBoundingBox y mapCenter tambien lo respetan.
    LaunchedEffect(supPx, infPx) {
        mapView.setMapCenterOffset(0, (supPx - infPx) / 2)
        mapView.invalidate()
    }
    /** El encuadre debe caber en el hueco, no en toda la vista. */
    fun escalaHueco(): Float {
        val h = mapView.height.takeIf { it > 0 } ?: return 1f
        val hueco = (h - supPx - infPx).coerceAtLeast(h / 4)
        return (h.toFloat() / hueco).coerceIn(1f, 4f)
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
    LaunchedEffect(puntos, colorBarato, colorCaro, colorNormal, colorHalo, colorTexto) {
        capas.forEach { mapView.overlays.remove(it) }
        if (puntos.isEmpty()) {
            capas.fill(null)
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
                .setMinZoomShowLabels(ZOOM_ETIQUETAS)
                .setLabelPolicy(SimpleFastPointOverlayOptions.LabelPolicy.DENSITY_THRESHOLD)
                .setMaxNShownLabels(200)
        )
        capaPuntos.setOnClickListener { _, indice ->
            if (indice != null) puntos.getOrNull(indice)?.let { alClick(it.id) }
        }
        capas[0] = capaHalo
        capas[1] = capaPuntos
        // Por encima de la ruta, por debajo del usuario.
        val base = if (linea in mapView.overlays) 1 else 0
        mapView.overlays.add(base, capaHalo)
        mapView.overlays.add(base + 1, capaPuntos)
        mapView.invalidate()
    }

    // La seleccion se encuadra al elegirla (o si cambia el hueco), no con cada lectura del GPS.
    LaunchedEffect(seleccionado, puntos.isNotEmpty(), infPx) {
        val indice = puntos.indexOfFirst { it.id == seleccionado }
        capas[1]?.setSelectedPoint(indice.takeIf { it >= 0 })
        if (indice < 0) {
            mapView.invalidate()
            return@LaunchedEffect
        }
        val p = puntos[indice]
        val ptEstacion = GeoPoint(p.lat, p.lon)
        val encuadrar = {
            control.ignorarHasta = SystemClock.uptimeMillis() + 2_000
            val u = usuarioActual
            if (u != null) {
                val box = BoundingBox.fromGeoPoints(listOf(ptEstacion, GeoPoint(u.first, u.second)))
                    .increaseByScale(1.4f * escalaHueco())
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

    // --- encuadre: la ruta si la hay; si no, todos los puntos y el usuario.
    LaunchedEffect(claveEncuadre) {
        val geo = if (ruta.isNotEmpty()) {
            ruta.map { GeoPoint(it.lat, it.lon) }
        } else {
            puntos.map { GeoPoint(it.lat, it.lon) } + listOfNotNull(usuario?.let { GeoPoint(it.first, it.second) })
        }
        if (geo.isEmpty()) return@LaunchedEffect
        val encuadrar = {
            control.ignorarHasta = SystemClock.uptimeMillis() + 2_000
            if (geo.size == 1) {
                mapView.controller.setZoom(14.0)
                mapView.controller.setCenter(geo.single())
            } else {
                mapView.zoomToBoundingBox(BoundingBox.fromGeoPoints(geo).increaseByScale(1.25f * escalaHueco()), false)
                mapView.controller.setZoom(mapView.zoomLevelDouble.coerceAtMost(15.0))
            }
            mapView.invalidate()
        }
        if (mapView.width > 0) encuadrar() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> encuadrar() }
    }

    // --- centrar en el usuario a peticion (boton de recentrar)
    LaunchedEffect(peticionCentrarUsuario) {
        val u = usuarioActual ?: return@LaunchedEffect
        if (peticionCentrarUsuario == 0) return@LaunchedEffect
        control.ignorarHasta = SystemClock.uptimeMillis() + 2_000
        mapView.controller.animateTo(GeoPoint(u.first, u.second), 14.5, null)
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
    Box(modifier.clipToBounds()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Text(
            if (ruta.isEmpty()) "© IGN España (CC BY 4.0)"
            else "© IGN España · Ruta © OpenStreetMap (OSRM)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(contentPadding)
                .padding(8.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
