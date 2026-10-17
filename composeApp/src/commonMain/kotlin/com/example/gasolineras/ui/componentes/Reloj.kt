package com.example.gasolineras.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Hora local actual (zona del sistema). */
internal fun ahoraLocal(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

/** Hora local que cambia al empezar cada minuto: un solo tick por pantalla para "Abierta / Cierra pronto". */
@Composable
fun rememberMinutoActual(): LocalDateTime {
    val minuto by produceState(ahoraLocal()) {
        while (true) {
            val ms = Clock.System.now().toEpochMilliseconds()
            delay(60_000 - ms % 60_000)
            value = ahoraLocal()
        }
    }
    return minuto
}
