package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.example.gasolineras.core.theme.LocalDarkTheme
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKMapView
import platform.MapKit.MKPointAnnotation
import platform.UIKit.UIUserInterfaceStyle

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun SingleStationMap(
    latitude: Double,
    longitude: Double,
    title: String,
    user: Pair<Double, Double>?,
    modifier: Modifier
) {
    val dark = LocalDarkTheme.current // tema de la app, no el del sistema
    val mapInstance = remember { MKMapView().apply { showsUserLocation = user != null } }
    val pin = remember { MKPointAnnotation().also { mapInstance.addAnnotation(it) } }

    // Solo se re-centra si cambia la gasolinera: el paneo/zoom del usuario sobrevive a las recomposiciones.
    LaunchedEffect(latitude, longitude, title) {
        val center = CLLocationCoordinate2DMake(latitude, longitude)
        pin.setCoordinate(center)
        pin.setTitle(title)
        mapInstance.setRegion(MKCoordinateRegionMakeWithDistance(center, 800.0, 800.0), animated = false)
    }

    LaunchedEffect(dark) {
        mapInstance.overrideUserInterfaceStyle =
            if (dark) UIUserInterfaceStyle.UIUserInterfaceStyleDark
            else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }

    UIKitView(factory = { mapInstance }, modifier = modifier)
}
