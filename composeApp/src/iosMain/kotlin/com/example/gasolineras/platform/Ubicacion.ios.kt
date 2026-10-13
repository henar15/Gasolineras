package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.CoreLocation.kCLLocationAccuracyHundredMeters
import platform.Foundation.NSError
import platform.darwin.NSObject

@Composable
actual fun rememberUbicacionService(): UbicacionService = remember { IosUbicacionService() }

// Requiere la clave NSLocationWhenInUseUsageDescription en el Info.plist de la app iOS.
@OptIn(ExperimentalForeignApi::class)
private class IosUbicacionService : NSObject(), CLLocationManagerDelegateProtocol, UbicacionService {

    private val manager = CLLocationManager()
    private var callback: ((UbicacionResultado) -> Unit)? = null

    init {
        manager.delegate = this
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    override fun solicitar(onResultado: (UbicacionResultado) -> Unit) {
        callback = onResultado
        procesarEstado()
    }

    private fun procesarEstado() {
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusNotDetermined -> manager.requestWhenInUseAuthorization()
            kCLAuthorizationStatusDenied,
            kCLAuthorizationStatusRestricted -> entregar(UbicacionResultado.PermisoDenegado)
            else -> manager.requestLocation()
        }
    }

    private fun entregar(resultado: UbicacionResultado) {
        val cb = callback
        callback = null
        cb?.invoke(resultado)
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        if (callback != null && manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) {
            procesarEstado()
        }
    }

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        val ubicacion = didUpdateLocations.lastOrNull() as? CLLocation
        if (ubicacion == null) {
            entregar(UbicacionResultado.NoDisponible)
            return
        }
        ubicacion.coordinate.useContents {
            entregar(UbicacionResultado.Ok(latitude, longitude))
        }
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        entregar(UbicacionResultado.NoDisponible)
    }
}
