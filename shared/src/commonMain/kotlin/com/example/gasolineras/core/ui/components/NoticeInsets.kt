package com.example.gasolineras.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The bottom space taken by the floating notice (today the storage read banner). The notice publishes its height here
 * and whatever sits at the foot of the screen (snackbars, the detail action bar) rises by that much, so none of them
 * lies under it. The notice itself never pushes the content.
 */
class NoticeInsets {
    /** Height of the notice on screen with its margins; 0 while there is none. */
    var bannerHeight: Dp by mutableStateOf(0.dp)

    /** [base] (the margin an element keeps from the bottom) raised over the notice. */
    fun lift(base: Dp): Dp = base + bannerHeight
}

/** Provided by the root; the default (no notice) serves previews and tests. Ambient because it reaches many screens. */
@Suppress("CompositionLocalAllowlist")
val LocalNoticeInsets = staticCompositionLocalOf { NoticeInsets() }

/** Raises this element over the floating notice (snackbar hosts and bottom bars). */
@Composable
fun Modifier.aboveNotices(): Modifier = padding(bottom = LocalNoticeInsets.current.lift(0.dp))
