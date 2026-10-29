package com.example.gasolineras.features.explore.ui.components

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/** What the focused search field does with a key before anyone else sees it. */
internal enum class SearchKeyAction {
    /** Not ours: typing, or the screen. */
    PASS,

    /** Swallowed so it does not also reach "back" (Escape key up). */
    CONSUME,

    /** Close the suggestions panel and drop the focus (Escape key down). */
    CLOSE
}

/**
 * Escape in the search field closes the suggestions and drops the focus, like the first "back" on Android. It acts on
 * the key down, because on the web the key up never reaches a focused text field (Compose Multiplatform 1.12.2); the
 * key up is still swallowed in case it does arrive, so it does not reach the back dispatcher and close the detail.
 */
internal fun searchKeyAction(key: Key, type: KeyEventType): SearchKeyAction = when {
    key != Key.Escape -> SearchKeyAction.PASS
    type == KeyEventType.KeyDown -> SearchKeyAction.CLOSE
    else -> SearchKeyAction.CONSUME
}

/** Applies [searchKeyAction] to a key event of the search field; true when the event is taken. */
internal fun handleSearchKey(event: KeyEvent, onEscape: () -> Unit): Boolean =
    when (searchKeyAction(event.key, event.type)) {
        SearchKeyAction.PASS -> false
        SearchKeyAction.CONSUME -> true
        SearchKeyAction.CLOSE -> {
            onEscape()
            true
        }
    }
