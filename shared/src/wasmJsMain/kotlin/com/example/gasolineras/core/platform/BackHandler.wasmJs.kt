package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

// Back goes through the navigationevent dispatcher that Navigation 3 uses: Escape (Compose's own input) and the
// browser's back (BrowserBackBridge, core/navigation) reach the innermost enabled handler first.
@Composable
actual fun HandleBack(active: Boolean, onBack: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = active,
        onBackCompleted = onBack,
    )
}
