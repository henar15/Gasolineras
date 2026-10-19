package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.example.gasolineras.ui.theme.LocalTemaOscuro
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKMapView
import platform.MapKit.MKPointAnnotation
import platform.UIKit.UIUserInterfaceStyle

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun MapaGasolinera(
    latitud: Double,
    longitud: Double,
    titulo: String,
    usuario: Pair<Double, Double>?,
    modifier: Modifier
) {
    val oscuro = LocalTemaOscuro.current // tema de la app, no el del sistema
    val mapa = remember { MKMapView().apply { showsUserLocation = usuario != null } }
    val pin = remember { MKPointAnnotation().also { mapa.addAnnotation(it) } }

    // Solo se re-centra si cambia la gasolinera: el paneo/zoom del usuario sobrevive a las recomposiciones.
    LaunchedEffect(latitud, longitud, titulo) {
        val centro = CLLocationCoordinate2DMake(latitud, longitud)
        pin.setCoordinate(centro)
        pin.setTitle(titulo)
        mapa.setRegion(MKCoordinateRegionMakeWithDistance(centro, 800.0, 800.0), animated = false)
    }

    LaunchedEffect(oscuro) {
        mapa.overrideUserInterfaceStyle =
            if (oscuro) UIUserInterfaceStyle.UIUserInterfaceStyleDark
            else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }

    UIKitView(factory = { mapa }, modifier = modifier)
}
