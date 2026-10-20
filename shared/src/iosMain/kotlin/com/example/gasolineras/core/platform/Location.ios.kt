package com.example.gasolineras.core.platform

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
import com.example.gasolineras.core.domain.LocationResult

/** Maximum age of the last known position to use it as the first answer. */
private const val MAX_AGE_S = 10 * 60.0

@Composable
actual fun rememberLocationService(): LocationService = remember { IosLocationService() }

// Requires the NSLocationWhenInUseUsageDescription key in the iOS app Info.plist.
@OptIn(ExperimentalForeignApi::class)
private class IosLocationService : LocationService {

    private val manager = CLLocationManager()
    private var callback: ((LocationResult) -> Unit)? = null

    // Kotlin/Native does not allow mixing an Objective-C supertype (NSObject) with a Kotlin interface: the delegate
    // is a separate object. CLLocationManager keeps it with a weak reference, so this field keeps it alive.
    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {

        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            if (callback != null && manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) {
                processState()
            }
        }

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val location = didUpdateLocations.lastOrNull() as? CLLocation
            if (location == null) {
                deliver(LocationResult.Unavailable)
                return
            }
            location.coordinate.useContents {
                deliver(LocationResult.Ok(latitude, longitude))
            }
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            deliver(LocationResult.Unavailable)
        }
    }

    init {
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    override fun request(onResult: (LocationResult) -> Unit) {
        callback = onResult
        processState()
    }

    private fun processState() {
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusNotDetermined -> manager.requestWhenInUseAuthorization()
            kCLAuthorizationStatusDenied,
            kCLAuthorizationStatusRestricted -> deliver(LocationResult.PermissionDenied)
            else -> {
                // Immediate answer with the last position if recent; then the fresh one arrives.
                manager.location?.takeIf { it.timestamp.timeIntervalSinceNow > -MAX_AGE_S }?.let { latest ->
                    latest.coordinate.useContents { callback?.invoke(LocationResult.Ok(latitude, longitude)) }
                }
                manager.requestLocation()
            }
        }
    }

    private fun deliver(result: LocationResult) {
        val cb = callback
        callback = null
        cb?.invoke(result)
    }
}
