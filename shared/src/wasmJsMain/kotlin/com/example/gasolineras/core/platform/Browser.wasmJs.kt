package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window

private const val DIRECTIONS_URL = "https://www.google.com/maps/dir/?api=1&destination="
private const val NEW_TAB = "_blank"

/** Opens Google Maps with directions to the destination in a new tab (the name is not needed, as on iOS). */
@Composable
actual fun rememberBrowser(): (latitude: Double, longitude: Double, name: String) -> Unit =
    remember {
        val action: (Double, Double, String) -> Unit = { latitude, longitude, _ ->
            window.open("$DIRECTIONS_URL$latitude,$longitude", NEW_TAB)
        }
        action
    }
