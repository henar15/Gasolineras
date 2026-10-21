package com.example.gasolineras.core.theme.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Haptic vocabulary of the app, with the Compose semantic types (each platform translates them to its native pattern:
 * VibrationEffect on Android, UIFeedbackGenerator on iOS). Few and meaningful: tapping a card or opening a screen
 * does not vibrate; choosing an option or finishing an action does.
 */
@Stable
class Haptics(private val h: HapticFeedback) {
    /** Choose one option among several (fuel, order, radius, theme). */
    fun selection() = h.performHapticFeedback(HapticFeedbackType.SegmentTick)

    /** Toggle something on/off (brand chip, switch). */
    fun toggle(active: Boolean) =
        h.performHapticFeedback(if (active) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    /** Each step of a slider. */
    fun step() = h.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)

    /** Action finished successfully (prices updated, opening navigation). */
    fun confirm() = h.performHapticFeedback(HapticFeedbackType.Confirm)

    /** Something failed. */
    fun error() = h.performHapticFeedback(HapticFeedbackType.Reject)
}

@Composable
fun rememberHaptics(): Haptics {
    val h = LocalHapticFeedback.current
    return remember(h) { Haptics(h) }
}
