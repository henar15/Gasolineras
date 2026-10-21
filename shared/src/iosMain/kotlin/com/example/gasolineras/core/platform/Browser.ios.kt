package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
actual fun rememberBrowser(): (latitude: Double, longitude: Double, name: String) -> Unit =
    remember {
        val action: (Double, Double, String) -> Unit = { latitude, longitude, _ ->
            val url = NSURL.URLWithString("http://maps.apple.com/?daddr=$latitude,$longitude&dirflg=d")
            if (url != null) {
                UIApplication.sharedApplication.openURL(
                    url,
                    options = emptyMap<Any?, Any>(),
                    completionHandler = null
                )
            }
        }
        action
    }
