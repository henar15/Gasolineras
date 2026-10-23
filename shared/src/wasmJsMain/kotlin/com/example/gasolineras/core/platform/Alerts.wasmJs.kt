package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// Alerts: a web page cannot check prices in the background. Not available, and the permission is never granted.

@Composable
actual fun rememberAlertsControl(): AlertsControl = remember {
    object : AlertsControl {
        override val available = false
        override fun scheduleWork(activeList: Boolean) = Unit
        override fun requestPermission(onResult: (Boolean) -> Unit) = onResult(false)
    }
}
