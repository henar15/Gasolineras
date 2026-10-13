package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

@Composable
actual fun MapaGasolinera(
    latitud: Double,
    longitud: Double,
    titulo: String,
    modifier: Modifier
) {
    val context = LocalContext.current
    val mapView = remember {
        // osmdroid exige un user agent propio y una carpeta de cache escribible.
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            val base = File(context.cacheDir, "osmdroid")
            osmdroidBasePath = base
            osmdroidTileCache = File(base, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { mapa ->
            val punto = GeoPoint(latitud, longitud)
            mapa.overlays.clear()
            mapa.controller.setZoom(17.0)
            mapa.controller.setCenter(punto)
            val marcador = Marker(mapa).apply {
                position = punto
                title = titulo
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            mapa.overlays.add(marcador)
            mapa.invalidate()
        }
    )
}
