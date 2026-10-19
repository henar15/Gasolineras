package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable

// ---------------------------------------------------------------------------
// Alertas de precio de las favoritas: comprobacion periodica en segundo plano + notificacion.
// Android: WorkManager. iOS: pendiente (BGTaskScheduler), de momento no hace nada.
// ---------------------------------------------------------------------------

interface AlertsControl {
    /** true si esta plataforma puede avisar en segundo plano. */
    val available: Boolean

    /** Activa la comprobacion periodica o la cancela si ya no hay ninguna favorita con umbral. */
    fun scheduleWork(activeList: Boolean)

    /** Pide permiso de notificaciones si hace falta; [onResultado] = si se podran mostrar. */
    fun requestPermission(onResult: (Boolean) -> Unit)
}

@Composable
expect fun rememberAlertsControl(): AlertsControl
