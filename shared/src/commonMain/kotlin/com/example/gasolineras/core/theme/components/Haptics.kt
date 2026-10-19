package com.example.gasolineras.core.theme.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Vocabulario haptico de la app, con los tipos semanticos de Compose (cada plataforma los traduce a
 * su patron nativo: VibrationEffect en Android, UIFeedbackGenerator en iOS). Pocas y con sentido:
 * pulsar una card o abrir una pantalla no vibra; elegir una opcion o terminar una accion, si.
 */
@Stable
class Haptics(private val h: HapticFeedback) {
    /** Elegir una opcion entre varias (combustible, orden, radio, tema). */
    fun selection() = h.performHapticFeedback(HapticFeedbackType.SegmentTick)

    /** Activar/desactivar algo (chip de marca, switch). */
    fun toggle(active: Boolean) =
        h.performHapticFeedback(if (active) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    /** Cada paso de un slider. */
    fun step() = h.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)

    /** Accion terminada bien (precios actualizados, abrir la navegacion). */
    fun confirm() = h.performHapticFeedback(HapticFeedbackType.Confirm)

    /** Algo ha fallado. */
    fun error() = h.performHapticFeedback(HapticFeedbackType.Reject)
}

@Composable
fun rememberHaptics(): Haptics {
    val h = LocalHapticFeedback.current
    return remember(h) { Haptics(h) }
}
