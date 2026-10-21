package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable

// ---------------------------------------------------------------------------
// Price alerts for the favorites: periodic background check + notification. Android: WorkManager. iOS: pending
// (BGTaskScheduler), for now it does nothing.
// ---------------------------------------------------------------------------

interface AlertsControl {
    /** true if this platform can notify in the background. */
    val available: Boolean

    /** Enables the periodic check or cancels it if no favorite with a threshold is left. */
    fun scheduleWork(activeList: Boolean)

    /** Asks for the notification permission if needed; [onResult] = whether they will be able to be shown. */
    fun requestPermission(onResult: (Boolean) -> Unit)
}

@Composable
expect fun rememberAlertsControl(): AlertsControl
