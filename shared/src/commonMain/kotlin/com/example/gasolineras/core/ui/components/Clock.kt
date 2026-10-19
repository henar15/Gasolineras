package com.example.gasolineras.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Current local time (system zone). */
internal fun localNow(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

/** Local time that changes at the start of every minute: a single tick per screen for "Open / Closes soon". */
@Composable
fun rememberCurrentMinute(): LocalDateTime {
    val minute by produceState(localNow()) {
        while (true) {
            val ms = Clock.System.now().toEpochMilliseconds()
            delay(60_000 - ms % 60_000)
            value = localNow()
        }
    }
    return minute
}
