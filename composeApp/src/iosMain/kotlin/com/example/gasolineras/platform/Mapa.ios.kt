package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKMapView
import platform.MapKit.MKPointAnnotation

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun MapaGasolinera(
    latitud: Double,
    longitud: Double,
    titulo: String,
    modifier: Modifier
) {
    UIKitView(
        factory = { MKMapView() },
        modifier = modifier,
        update = { mapa ->
            val centro = CLLocationCoordinate2DMake(latitud, longitud)
            mapa.setRegion(MKCoordinateRegionMakeWithDistance(centro, 800.0, 800.0), animated = false)
            mapa.removeAnnotations(mapa.annotations)
            val pin = MKPointAnnotation()
            pin.setCoordinate(centro)
            pin.setTitle(titulo)
            mapa.addAnnotation(pin)
        }
    )
}
