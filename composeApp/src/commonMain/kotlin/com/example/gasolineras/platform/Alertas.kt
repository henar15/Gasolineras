package com.example.gasolineras.platform

import androidx.compose.runtime.Composable

// ---------------------------------------------------------------------------
// Alertas de precio de las favoritas: comprobacion periodica en segundo plano + notificacion.
// Android: WorkManager. iOS: pendiente (BGTaskScheduler), de momento no hace nada.
// ---------------------------------------------------------------------------

interface ControlAlertas {
    /** true si esta plataforma puede avisar en segundo plano. */
    val disponible: Boolean

    /** Activa la comprobacion periodica o la cancela si ya no hay ninguna favorita con umbral. */
    fun programar(activas: Boolean)

    /** Pide permiso de notificaciones si hace falta; [onResultado] = si se podran mostrar. */
    fun pedirPermiso(onResultado: (Boolean) -> Unit)
}

@Composable
expect fun rememberControlAlertas(): ControlAlertas
