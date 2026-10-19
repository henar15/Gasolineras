package com.example.gasolineras.core.platform

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.example.gasolineras.core.theme.LocalDarkTheme
import com.example.gasolineras.core.utils.GeoCoordinate
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.MapKit.MKCoordinateRegionMake
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKCoordinateSpanMake
import platform.MapKit.MKMapView
import platform.MapKit.MKPointAnnotation
import platform.UIKit.UIUserInterfaceStyle
import kotlin.math.abs

/** MapKit no agrupa miles de anotaciones con fluidez: se pintan las mas baratas (vienen ordenadas). */
private const val MAX_ANNOTATIONS = 1500

/**
 * Version basica: anotaciones con el precio como titulo. Pendiente en iOS: colores por precio,
 * dibujar la ruta (MKPolyline + delegado) y avisar del toque en un punto.
 * Pendiente en iOS: onCamaraMovidaPorUsuario y peticionCamara.
 */
@OptIn(ExperimentalForeignApi::class)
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
    val dark = LocalDarkTheme.current
    val mapInstance = remember { MKMapView() }

    LaunchedEffect(user != null) { mapInstance.showsUserLocation = user != null }

    LaunchedEffect(points) {
        mapInstance.removeAnnotations(mapInstance.annotations)
        mapInstance.addAnnotations(
            points.take(MAX_ANNOTATIONS).map { p ->
                MKPointAnnotation().apply {
                    setCoordinate(CLLocationCoordinate2DMake(p.lat, p.lon))
                    setTitle(p.label)
                }
            }
        )
    }

    LaunchedEffect(framingKey) {
        mapInstance.showAnnotations(mapInstance.annotations, animated = false)
    }

    LaunchedEffect(selectedItem, user, points.isNotEmpty()) {
        val p = points.firstOrNull { it.id == selectedItem } ?: return@LaunchedEffect
        val stationCoord = CLLocationCoordinate2DMake(p.lat, p.lon)
        if (user != null) {
            val centerLat = (p.lat + user.first) / 2.0
            val centerLon = (p.lon + user.second) / 2.0
            val spanLat = (abs(p.lat - user.first) * 1.5 + 0.01).coerceAtLeast(0.01)
            val spanLon = (abs(p.lon - user.second) * 1.5 + 0.01).coerceAtLeast(0.01)
            val region = MKCoordinateRegionMake(
                CLLocationCoordinate2DMake(centerLat, centerLon),
                MKCoordinateSpanMake(spanLat, spanLon)
            )
            mapInstance.setRegion(region, animated = true)
        } else {
            mapInstance.setRegion(MKCoordinateRegionMakeWithDistance(stationCoord, 1200.0, 1200.0), animated = true)
        }
    }

    LaunchedEffect(dark) {
        mapInstance.overrideUserInterfaceStyle =
            if (dark) UIUserInterfaceStyle.UIUserInterfaceStyleDark
            else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }

    UIKitView(factory = { mapInstance }, modifier = modifier)
}

// iOS no tiene boton atras del sistema: la navegacion es con los botones de la propia app.
@Composable
actual fun HandleBack(active: Boolean, onBack: () -> Unit) = Unit

// Anuncios: aun no hay AdMob en iOS. No ocupan sitio.

@Composable
actual fun adsAvailable(): Boolean = false

@Composable
actual fun BannerAd(modifier: Modifier) = Unit

@Composable
actual fun NativeAdSlot(gap: Int, modifier: Modifier) = Unit

@Composable
actual fun rememberAdsPrivacy(): (() -> Unit)? = null

// Alertas: pendiente (BGTaskScheduler + UNUserNotificationCenter).

@Composable
actual fun rememberAlertsControl(): AlertsControl = remember {
    object : AlertsControl {
        override val available = false
        override fun scheduleWork(activeList: Boolean) = Unit
        override fun requestPermission(onResult: (Boolean) -> Unit) = onResult(false)
    }
}
