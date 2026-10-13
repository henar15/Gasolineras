package com.example.gasolineras.platform

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberNavegador(): (latitud: Double, longitud: Double, nombre: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        val accion: (Double, Double, String) -> Unit = { latitud, longitud, nombre ->
            val geo = Uri.parse("geo:$latitud,$longitud?q=$latitud,$longitud(${Uri.encode(nombre)})")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, geo))
            } catch (e: ActivityNotFoundException) {
                // Sin app de mapas: abrimos el navegador.
                val web = Uri.parse("https://www.openstreetmap.org/?mlat=$latitud&mlon=$longitud#map=17/$latitud/$longitud")
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, web))
                } catch (e2: ActivityNotFoundException) {
                    // Nada que hacer.
                }
            }
        }
        accion
    }
}
