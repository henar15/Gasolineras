package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.gasolineras.core.domain.LocationResult

// Location: the browser's geolocation is evaluated later (R5). For now the position is never available.

@Composable
actual fun rememberLocationService(): LocationService = remember {
    object : LocationService {
        override fun request(onResult: (LocationResult) -> Unit) = onResult(LocationResult.Unavailable)
    }
}
