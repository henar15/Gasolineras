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
import platform.Foundation.timeIntervalSinceNow
import platform.darwin.NSObject

/** Edad maxima de la ultima posicion conocida para usarla como primera respuesta. */
private const val MAX_EDAD_S = 10 * 60.0

@Composable
actual fun rememberUbicacionService(): UbicacionService = remember { IosUbicacionService() }

// Requiere la clave NSLocationWhenInUseUsageDescription en el Info.plist de la app iOS.
@OptIn(ExperimentalForeignApi::class)
private class IosUbicacionService : UbicacionService {

    private val manager = CLLocationManager()
    private var callback: ((UbicacionResultado) -> Unit)? = null

    // Kotlin/Native no permite mezclar un supertipo Objective-C (NSObject) con una interfaz Kotlin: el delegado
    // es un objeto aparte. CLLocationManager lo guarda con referencia debil, asi que este campo lo mantiene vivo.
    private val delegado = object : NSObject(), CLLocationManagerDelegateProtocol {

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

    init {
        manager.delegate = delegado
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
            else -> {
                // Respuesta inmediata con la ultima posicion si es reciente; luego llega la fresca.
                manager.location?.takeIf { it.timestamp.timeIntervalSinceNow > -MAX_EDAD_S }?.let { ultima ->
                    ultima.coordinate.useContents { callback?.invoke(UbicacionResultado.Ok(latitude, longitude)) }
                }
                manager.requestLocation()
            }
        }
    }

    private fun entregar(resultado: UbicacionResultado) {
        val cb = callback
        callback = null
        cb?.invoke(resultado)
    }
}
