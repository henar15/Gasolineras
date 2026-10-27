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

    /** Swallowed so it does not also reach "back" (Escape key down). */
    CONSUME,

    /** Close the suggestions panel and drop the focus (Escape key up). */
    CLOSE
}

/**
 * Escape in the search field closes the suggestions and drops the focus, like the first "back" on Android. Both halves
 * of the key press are taken while the field has the focus: the one left over would reach the back dispatcher and also
 * close the detail behind.
 */
internal fun searchKeyAction(key: Key, type: KeyEventType): SearchKeyAction = when {
    key != Key.Escape -> SearchKeyAction.PASS
    type == KeyEventType.KeyUp -> SearchKeyAction.CLOSE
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
