package com.example.gasolineras.platform

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.ui.theme.LocalTemaOscuro
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLLocationCoordinate2DMake
import kotlin.math.abs
import platform.MapKit.MKCoordinateRegionMake
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKCoordinateSpanMake
import platform.MapKit.MKMapView
import platform.MapKit.MKPointAnnotation
import platform.UIKit.UIUserInterfaceStyle

/** MapKit no agrupa miles de anotaciones con fluidez: se pintan las mas baratas (vienen ordenadas). */
private const val MAX_ANOTACIONES = 1500

/**
 * Version basica: anotaciones con el precio como titulo. Pendiente en iOS: colores por precio,
 * dibujar la ruta (MKPolyline + delegado) y avisar del toque en un punto.
 * Pendiente en iOS: onCamaraMovidaPorUsuario y peticionCentrarUsuario.
 */
@OptIn(ExperimentalForeignApi::class)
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
    val oscuro = LocalTemaOscuro.current
    val mapa = remember { MKMapView() }

    LaunchedEffect(usuario != null) { mapa.showsUserLocation = usuario != null }

    LaunchedEffect(puntos) {
        mapa.removeAnnotations(mapa.annotations)
        mapa.addAnnotations(
            puntos.take(MAX_ANOTACIONES).map { p ->
                MKPointAnnotation().apply {
                    setCoordinate(CLLocationCoordinate2DMake(p.lat, p.lon))
                    setTitle(p.etiqueta)
                }
            }
        )
    }

    LaunchedEffect(claveEncuadre) {
        mapa.showAnnotations(mapa.annotations, animated = false)
    }

    LaunchedEffect(seleccionado, usuario, puntos.isNotEmpty()) {
        val p = puntos.firstOrNull { it.id == seleccionado } ?: return@LaunchedEffect
        val coordEstacion = CLLocationCoordinate2DMake(p.lat, p.lon)
        if (usuario != null) {
            val centerLat = (p.lat + usuario.first) / 2.0
            val centerLon = (p.lon + usuario.second) / 2.0
            val spanLat = (abs(p.lat - usuario.first) * 1.5 + 0.01).coerceAtLeast(0.01)
            val spanLon = (abs(p.lon - usuario.second) * 1.5 + 0.01).coerceAtLeast(0.01)
            val region = MKCoordinateRegionMake(
                CLLocationCoordinate2DMake(centerLat, centerLon),
                MKCoordinateSpanMake(spanLat, spanLon)
            )
            mapa.setRegion(region, animated = true)
        } else {
            mapa.setRegion(MKCoordinateRegionMakeWithDistance(coordEstacion, 1200.0, 1200.0), animated = true)
        }
    }

    LaunchedEffect(oscuro) {
        mapa.overrideUserInterfaceStyle =
            if (oscuro) UIUserInterfaceStyle.UIUserInterfaceStyleDark
            else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }

    UIKitView(factory = { mapa }, modifier = modifier)
}

// iOS no tiene boton atras del sistema: la navegacion es con los botones de la propia app.
@Composable
actual fun ManejarAtras(activo: Boolean, onAtras: () -> Unit) = Unit

// Anuncios: aun no hay AdMob en iOS. No ocupan sitio.

@Composable
actual fun anunciosDisponibles(): Boolean = false

@Composable
actual fun AnuncioBanner(modifier: Modifier) = Unit

@Composable
actual fun AnuncioNativo(hueco: Int, modifier: Modifier) = Unit

@Composable
actual fun rememberPrivacidadAnuncios(): (() -> Unit)? = null

// Alertas: pendiente (BGTaskScheduler + UNUserNotificationCenter).

@Composable
actual fun rememberControlAlertas(): ControlAlertas = remember {
    object : ControlAlertas {
        override val disponible = false
        override fun programar(activas: Boolean) = Unit
        override fun pedirPermiso(onResultado: (Boolean) -> Unit) = onResultado(false)
    }
}
