package com.example.gasolineras.core.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

private class PendingCallback {
    var callback: ((LocationResult) -> Unit)? = null
}

@Composable
actual fun rememberLocationService(): LocationService {
    val context = LocalContext.current
    val pending = remember { PendingCallback() }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cb = pending.callback ?: return@rememberLauncherForActivityResult
        pending.callback = null
        if (permissions.values.any { it }) {
            getLocation(context, cb)
        } else {
            cb(LocationResult.PermissionDenied)
        }
    }

    return remember(context, launcher) {
        object : LocationService {
            override fun request(onResult: (LocationResult) -> Unit) {
                if (hasPermission(context)) {
                    getLocation(context, onResult)
                } else {
                    pending.callback = onResult
                    launcher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
        }
    }
}

private fun hasPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** Edad maxima de la ultima posicion conocida para usarla como primera respuesta. */
private const val MAX_AGE_MS = 10 * 60 * 1000L

/**
 * Dos pasos para no hacer esperar al usuario: la ultima posicion conocida (instantanea) si es
 * reciente, y despues una lectura fresca. El ViewModel ignora la segunda si apenas se ha movido.
 */
@SuppressLint("MissingPermission")
private fun getLocation(context: Context, onResult: (LocationResult) -> Unit) {
    val httpClient = LocationServices.getFusedLocationProviderClient(context)
    var freshDelivered = false // ambos listeners corren en el hilo principal
    httpClient.lastLocation.addOnSuccessListener { latest ->
        if (!freshDelivered && latest != null && System.currentTimeMillis() - latest.time < MAX_AGE_MS) {
            onResult(LocationResult.Ok(latest.latitude, latest.longitude))
        }
    }
    httpClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { location ->
            freshDelivered = true
            onResult(
                if (location != null) {
                    LocationResult.Ok(location.latitude, location.longitude)
                } else {
                    LocationResult.Unavailable
                }
            )
        }
        .addOnFailureListener { onResult(LocationResult.Unavailable) }
}
