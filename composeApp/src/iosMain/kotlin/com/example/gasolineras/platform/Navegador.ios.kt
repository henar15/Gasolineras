package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
actual fun rememberNavegador(): (latitud: Double, longitud: Double, nombre: String) -> Unit =
    remember {
        val accion: (Double, Double, String) -> Unit = { latitud, longitud, _ ->
            val url = NSURL.URLWithString("http://maps.apple.com/?daddr=$latitud,$longitud&dirflg=d")
            if (url != null) {
                UIApplication.sharedApplication.openURL(
                    url,
                    options = emptyMap<Any?, Any>(),
                    completionHandler = null
                )
            }
        }
        accion
    }
