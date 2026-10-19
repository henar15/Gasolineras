package com.example.gasolineras.platform

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.compose.foundation.background
import com.example.gasolineras.ui.theme.LocalTemaOscuro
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
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import com.example.gasolineras.domain.util.distanciaKm
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

/**
 * Mapa base del IGN (Instituto Geografico Nacional) por WMTS: datos abiertos CC BY 4.0, sin clave
 * y solo cubre Espana, que es justo lo que necesita la app. El servidor publico de OpenStreetMap
 * bloquea (403) a las apps que no cumplen su politica, y los estilos de CARTO ya exigen clave.
 */
internal object TeselasIgn : OnlineTileSourceBase(
    "IGNBase", 0, 19, 256, ".jpeg",
    arrayOf("https://www.ign.es/wmts/ign-base"),
    "\u00a9 IGN Espa\u00f1a"
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        baseUrl + "?service=WMTS&request=GetTile&version=1.0.0&layer=IGNBaseTodo&style=default" +
            "&format=image/jpeg&tilematrixset=GoogleMapsCompatible" +
            "&tilematrix=${MapTileIndex.getZoom(pMapTileIndex)}" +
            "&tilerow=${MapTileIndex.getY(pMapTileIndex)}" +
            "&tilecol=${MapTileIndex.getX(pMapTileIndex)}"
}

/**
 * Modo oscuro sin un segundo proveedor de teselas (los estilos oscuros gratuitos ya exigen clave):
 * se invierte la luminosidad y despues se gira el tono 180 grados, como el `invert + hue-rotate`
 * de CSS. Asi el agua sigue azul, los parques verdes y las autovias naranjas; solo invertir (lo de
 * antes) dejaba el agua marron y las carreteras azules. Se baja algo la saturacion y se comprime el
 * rango para que el fondo sea gris oscuro y no negro puro. Comparado sobre teselas reales del IGN.
 */
internal val FILTRO_OSCURO = ColorMatrixColorFilter(
    ColorMatrix().apply {
        setSaturation(0.8f)
        // Invertir.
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
        // Girar el tono 180 grados conservando la luminancia (devuelve a cada color su tono original).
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
        // Menos contraste: negro -> gris muy oscuro, blanco -> gris claro (no deslumbra).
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

internal val FONDO_CARGA_OSCURO = android.graphics.Color.rgb(36, 38, 40)
internal val LINEA_CARGA_OSCURO = android.graphics.Color.rgb(50, 53, 56)
internal val FONDO_CARGA_CLARO = android.graphics.Color.rgb(236, 236, 232)
internal val LINEA_CARGA_CLARO = android.graphics.Color.rgb(222, 222, 216)

private var configurado = false

internal fun configurarOsmdroid(context: Context) {
    if (configurado) return
    // osmdroid exige un user agent propio y una carpeta de cache escribible.
    Configuration.getInstance().apply {
        userAgentValue = context.packageName
        val base = File(context.cacheDir, "osmdroid")
        osmdroidBasePath = base
        osmdroidTileCache = File(base, "tiles")
    }
    configurado = true
}

@Composable
actual fun MapaGasolinera(
    latitud: Double,
    longitud: Double,
    titulo: String,
    usuario: Pair<Double, Double>?,
    modifier: Modifier
) {
    val context = LocalContext.current
    val oscuro = LocalTemaOscuro.current // tema de la app, no el del sistema
    val colorPin = MaterialTheme.colorScheme.primary.toArgb()
    val colorBorde = MaterialTheme.colorScheme.onPrimary.toArgb()

    val mapView = remember {
        configurarOsmdroid(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setTileSource(TeselasIgn)
            isTilesScaledToDpi = true
            minZoomLevel = 5.0
        }
    }
    val marcador = remember { Marker(mapView).apply { setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER) } }

    LaunchedEffect(oscuro) {
        mapView.overlayManager.tilesOverlay.apply {
            setColorFilter(if (oscuro) FILTRO_OSCURO else null)
            // Cuadricula que se ve mientras llegan las teselas: oscura en modo oscuro (si no, destella).
            loadingBackgroundColor = if (oscuro) FONDO_CARGA_OSCURO else FONDO_CARGA_CLARO
            loadingLineColor = if (oscuro) LINEA_CARGA_OSCURO else LINEA_CARGA_CLARO
        }
        mapView.invalidate()
    }

    LaunchedEffect(colorPin, colorBorde) { marcador.icon = pin(context, colorPin, colorBorde) }

    // Punto del usuario: mas pequeno y en el color terciario, para no competir con la gasolinera.
    val marcadorUsuario = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
            title = "Tu ubicaci\u00f3n"
        }
    }
    LaunchedEffect(usuario) {
        if (usuario == null) {
            mapView.overlays.remove(marcadorUsuario)
        } else {
            marcadorUsuario.icon = marcadorUbicacion(context)
            marcadorUsuario.position = GeoPoint(usuario.first, usuario.second)
            // Debajo de la gasolinera si se solapan.
            if (marcadorUsuario !in mapView.overlays) mapView.overlays.add(0, marcadorUsuario)
        }
        mapView.invalidate()
    }

    // Solo se re-encuadra si cambia la gasolinera: el paneo/zoom del usuario sobrevive a las recomposiciones.
    LaunchedEffect(latitud, longitud, titulo) {
        val gasolinera = GeoPoint(latitud, longitud)
        marcador.position = gasolinera
        marcador.title = titulo
        if (marcador !in mapView.overlays) mapView.overlays.add(marcador)
        val cerca = usuario?.let { distanciaKm(it.first, it.second, latitud, longitud) <= KM_ENCUADRE_CONJUNTO }
        if (usuario != null && cerca == true) {
            // Cerca: encuadre con los dos puntos, asi la distancia se entiende sin leerla.
            val caja = BoundingBox.fromGeoPoints(listOf(gasolinera, GeoPoint(usuario.first, usuario.second)))
            val encuadrar = {
                // Margen amplio: arriba tapa la barra de estado y abajo la hoja de la ficha.
                mapView.zoomToBoundingBox(caja.increaseByScale(2.6f), false)
                mapView.controller.setZoom(mapView.zoomLevelDouble.coerceAtMost(17.0))
            }
            if (mapView.width > 0) encuadrar() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> encuadrar() }
        } else {
            mapView.controller.setZoom(16.5)
            mapView.controller.setCenter(gasolinera)
        }
        mapView.invalidate()
    }

    // Ciclo de vida real de la Activity (pausa la descarga de teselas en segundo plano).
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

    Box(modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Text(
            "\u00a9 IGN Espa\u00f1a (CC BY 4.0)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Por encima de la hoja de detalle, que solapa la parte baja del mapa.
                .padding(end = 8.dp, bottom = 36.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/** Pin circular con el color primario del tema (el icono por defecto de osmdroid desentona). */
private fun pin(context: Context, relleno: Int, borde: Int): LayerDrawable {
    val dp = context.resources.displayMetrics.density
    val exterior = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(relleno)
        setStroke((3 * dp).toInt(), borde)
        setSize((28 * dp).toInt(), (28 * dp).toInt())
    }
    val centro = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(borde)
    }
    val inset = (10 * dp).toInt()
    return LayerDrawable(arrayOf(exterior, centro)).apply {
        setLayerInset(1, inset, inset, inset, inset)
    }
}

/**
 * "Estas aqui": punto azul con aro blanco y halo translucido, el simbolo que todo el mundo reconoce de
 * las apps de mapas. Azul fijo (no del tema) para que no se confunda con los puntos de precio, que
 * van en verde, neutro y rojo.
 */
internal fun marcadorUbicacion(context: Context): LayerDrawable {
    val dp = context.resources.displayMetrics.density
    val azul = 0xFF1A73E8.toInt()
    val halo = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(0x331A73E8)
        setStroke((1 * dp).toInt(), 0x661A73E8)
        setSize((34 * dp).toInt(), (34 * dp).toInt())
    }
    val aro = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(android.graphics.Color.WHITE)
    }
    val centro = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(azul)
    }
    return LayerDrawable(arrayOf(halo, aro, centro)).apply {
        setLayerInset(1, (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt())
        setLayerInset(2, (11 * dp).toInt(), (11 * dp).toInt(), (11 * dp).toInt(), (11 * dp).toInt())
    }
}

/** Si el usuario esta a menos de esto, el mapa encuadra los dos puntos; si no, solo la gasolinera. */
private const val KM_ENCUADRE_CONJUNTO = 5.0
