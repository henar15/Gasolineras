package com.example.gasolineras.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.theme.LocalPriceColors
import kotlinx.datetime.LocalDateTime

private const val MINUTES_PER_DAY = 24 * 60
private const val CLOSING_SOON_MINUTES = 60

/** True when an open station closes within the next hour (handling midnight wrap-around). */
internal fun isClosingSoon(status: OpeningStatus.Open, now: LocalDateTime): Boolean {
    val diff = status.closesAtMinute - (now.hour * 60 + now.minute)
    val remaining = if (diff <= 0) diff + MINUTES_PER_DAY else diff
    return remaining in 1..CLOSING_SOON_MINUTES
}

/** Green when open, amber in the last hour before closing, red when closed; null when unknown. */
@Composable
fun openingDotColor(
    status: OpeningStatus?,
    opens24h: Boolean,
    now: LocalDateTime,
    closed: Boolean = false
): Color? {
    val colors = LocalPriceColors.current
    return when {
        closed -> colors.expensive
        status is OpeningStatus.Open -> if (isClosingSoon(status, now)) colors.notice else colors.cheap
        status == OpeningStatus.Open24h || opens24h -> colors.cheap
        status is OpeningStatus.Closed -> colors.expensive
        else -> null
    }
}
