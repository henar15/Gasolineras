package com.example.gasolineras.core.platform

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberBrowser(): (latitude: Double, longitude: Double, name: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        val action: (Double, Double, String) -> Unit = { latitude, longitude, name ->
            val geo = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(name)})")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, geo))
            } catch (e: ActivityNotFoundException) {
                // Sin app de mapas: abrimos el navegador.
                val web = Uri.parse("https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=17/$latitude/$longitude")
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, web))
                } catch (e2: ActivityNotFoundException) {
                    // Nada que hacer.
                }
            }
        }
        action
    }
}
