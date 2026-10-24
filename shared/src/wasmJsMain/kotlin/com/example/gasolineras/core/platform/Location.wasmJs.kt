package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.gasolineras.core.domain.LocationResult

/** A position up to 10 minutes old is good enough, as on Android and iOS: the browser then answers at once. */
private const val MAX_AGE_MS = 10 * 60 * 1000

/** After this the browser gives up and reports a timeout (unavailable). */
private const val TIMEOUT_MS = 20_000

/**
 * The browser's geolocation (R5-D3). One request answers once: a recent position if the browser has one, otherwise a
 * fresh one, or the failure. The contract allows one or two answers. It needs a secure context (HTTPS or localhost):
 * on plain HTTP the browser denies it, which arrives as [LocationResult.PermissionDenied].
 */
@Composable
actual fun rememberLocationService(): LocationService = remember { BrowserLocationService() }

private class BrowserLocationService : LocationService {
    override fun request(onResult: (LocationResult) -> Unit) {
        currentPosition(
            maximumAgeMs = MAX_AGE_MS,
            timeoutMs = TIMEOUT_MS,
            onPosition = { latitude, longitude -> onResult(LocationResult.Ok(latitude, longitude)) },
            onError = { code -> onResult(geolocationFailure(code)) }
        )
    }
}

// The parameters are read by the JavaScript body, which detekt cannot see. Without the API it reports code 2
// (position unavailable).
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun currentPosition(
    maximumAgeMs: Int,
    timeoutMs: Int,
    onPosition: (Double, Double) -> Unit,
    onError: (Int) -> Unit
): Unit = js(
    """{
    if (!navigator.geolocation) {
        onError(2);
    } else {
        navigator.geolocation.getCurrentPosition(
            function (p) { onPosition(p.coords.latitude, p.coords.longitude); },
            function (e) { onError(e.code); },
            { maximumAge: maximumAgeMs, timeout: timeoutMs, enableHighAccuracy: false });
    }
}"""
)
