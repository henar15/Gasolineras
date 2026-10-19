package com.example.gasolineras.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.gasolineras.core.utils.localNow
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock

/** The app clock. The root provides the injected one; the default only serves previews. */
@Suppress("CompositionLocalAllowlist")
val LocalClock = staticCompositionLocalOf<Clock> { Clock.System }

/** Local time that changes at the start of every minute: a single tick per screen for "Open / Closes soon". */
@Composable
fun rememberCurrentMinute(): LocalDateTime {
    val clock = LocalClock.current
    val minute by produceState(clock.localNow()) {
        while (true) {
            val ms = clock.now().toEpochMilliseconds()
            delay(MINUTE_MS - ms % MINUTE_MS)
            value = clock.localNow()
        }
    }
    return minute
}

private const val MINUTE_MS = 60_000L
