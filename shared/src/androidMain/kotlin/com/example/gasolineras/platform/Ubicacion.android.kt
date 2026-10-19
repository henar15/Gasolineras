package com.example.gasolineras.platform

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

private class CallbackPendiente {
    var callback: ((UbicacionResultado) -> Unit)? = null
}

@Composable
actual fun rememberUbicacionService(): UbicacionService {
    val context = LocalContext.current
    val pendiente = remember { CallbackPendiente() }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val cb = pendiente.callback ?: return@rememberLauncherForActivityResult
        pendiente.callback = null
        if (permisos.values.any { it }) {
            obtenerUbicacion(context, cb)
        } else {
            cb(UbicacionResultado.PermisoDenegado)
        }
    }

    return remember(context, launcher) {
        object : UbicacionService {
            override fun solicitar(onResultado: (UbicacionResultado) -> Unit) {
                if (tienePermiso(context)) {
                    obtenerUbicacion(context, onResultado)
                } else {
                    pendiente.callback = onResultado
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

private fun tienePermiso(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** Edad maxima de la ultima posicion conocida para usarla como primera respuesta. */
private const val MAX_EDAD_MS = 10 * 60 * 1000L

/**
 * Dos pasos para no hacer esperar al usuario: la ultima posicion conocida (instantanea) si es
 * reciente, y despues una lectura fresca. El ViewModel ignora la segunda si apenas se ha movido.
 */
@SuppressLint("MissingPermission")
private fun obtenerUbicacion(context: Context, onResultado: (UbicacionResultado) -> Unit) {
    val cliente = LocationServices.getFusedLocationProviderClient(context)
    var frescaEntregada = false // ambos listeners corren en el hilo principal
    cliente.lastLocation.addOnSuccessListener { ultima ->
        if (!frescaEntregada && ultima != null && System.currentTimeMillis() - ultima.time < MAX_EDAD_MS) {
            onResultado(UbicacionResultado.Ok(ultima.latitude, ultima.longitude))
        }
    }
    cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { ubicacion ->
            frescaEntregada = true
            onResultado(
                if (ubicacion != null) {
                    UbicacionResultado.Ok(ubicacion.latitude, ubicacion.longitude)
                } else {
                    UbicacionResultado.NoDisponible
                }
            )
        }
        .addOnFailureListener { onResultado(UbicacionResultado.NoDisponible) }
}
