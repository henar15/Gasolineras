package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

@Composable
actual fun rememberCompartir(): (texto: String) -> Unit = remember {
    { texto ->
        val hoja = UIActivityViewController(activityItems = listOf(texto), applicationActivities = null)
        UIApplication.sharedApplication.keyWindow?.rootViewController
            ?.presentViewController(hoja, animated = true, completion = null)
    }
}
