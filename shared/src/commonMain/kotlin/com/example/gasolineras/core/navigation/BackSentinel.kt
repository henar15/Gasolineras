package com.example.gasolineras.core.navigation

/** Where the browser history stands for the web back bridge (D10, option B). */
internal enum class SentinelPhase {
    /** No sentinel: the current entry is the app's plain entry. */
    IDLE,

    /** The current entry is the sentinel: the browser's back pops it, and that pop is one back step. */
    ARMED,

    /** `history.back()` was asked to drop the sentinel and its `popstate` has not arrived yet: nothing is pushed. */
    RETIRING
}

/**
 * @param handlersEnabled whether the navigationevent dispatcher has any enabled back handler (last value it sent).
 * @param started whether the bridge is attached to the dispatcher; before and after, the history is left alone.
 */
internal data class SentinelState(
    val phase: SentinelPhase = SentinelPhase.IDLE,
    val handlersEnabled: Boolean = false,
    val started: Boolean = false
)

/** What reaches the bridge. `onSentinel` is read from `history.state` when the event happens. */
internal sealed interface SentinelEvent {
    /** The bridge was added to the dispatcher (page load or reload). */
    data class Started(val onSentinel: Boolean) : SentinelEvent

    /** The bridge was removed from the dispatcher. */
    data object Stopped : SentinelEvent

    /** The dispatcher reports whether any back handler is enabled; it only reports changes. */
    data class HandlersChanged(val enabled: Boolean) : SentinelEvent

    /** The browser fired `popstate` (back or forward inside the app's document); the current entry already changed. */
    data class PopState(val onSentinel: Boolean) : SentinelEvent
}

/** What the bridge must do, in order. */
internal enum class HistoryAction {
    /** `history.pushState(marker, "")`: a sentinel on top of the current entry, no URL. */
    PUSH_SENTINEL,

    /** `history.replaceState(null, "")`: the current entry stops being a sentinel. */
    UNMARK_CURRENT,

    /** `history.back()`: asynchronous, a `popstate` follows. */
    GO_BACK,

    /** One "back completed" through the navigationevent dispatcher. */
    DISPATCH_BACK
}

internal data class SentinelTransition(
    val state: SentinelState,
    val actions: List<HistoryAction> = emptyList()
)

/**
 * Keeps the browser's back button in step with the app's back handlers (D10, option B): while any handler is enabled
 * there is exactly one sentinel entry on top of the app's entry; the browser's back pops it and that pop is one "back
 * completed"; when no handler is left the sentinel is retired, so the next back leaves the app. Forward never reopens
 * anything. Pure: the web input (BrowserBackBridge.kt, wasmJsMain) feeds it events and carries out the actions.
 */
internal fun reduceSentinel(state: SentinelState, event: SentinelEvent): SentinelTransition = when (event) {
    is SentinelEvent.Started -> settle(
        SentinelState(handlersEnabled = state.handlersEnabled, started = true),
        before = if (event.onSentinel) listOf(HistoryAction.UNMARK_CURRENT) else emptyList()
    )
    SentinelEvent.Stopped -> SentinelTransition(SentinelState())
    is SentinelEvent.HandlersChanged -> settle(state.copy(handlersEnabled = event.enabled))
    is SentinelEvent.PopState -> popState(state, event.onSentinel)
}

private fun popState(state: SentinelState, onSentinel: Boolean): SentinelTransition = when {
    !state.started -> SentinelTransition(state)
    // Forward onto a sentinel this tab left behind: it is ours again (settle retires it if nothing is open).
    onSentinel -> settle(state.copy(phase = SentinelPhase.ARMED))
    // The user's back popped the armed sentinel: a new one goes on top at once, then one step back.
    state.phase == SentinelPhase.ARMED ->
        settle(state.copy(phase = SentinelPhase.IDLE), after = listOf(HistoryAction.DISPATCH_BACK))
    // The sentinel's own retirement, or a pop the bridge did not arm: nothing to dispatch.
    else -> settle(state.copy(phase = SentinelPhase.IDLE))
}

/** Puts the history where [state] says: one sentinel while a handler is enabled, none otherwise. */
private fun settle(
    state: SentinelState,
    before: List<HistoryAction> = emptyList(),
    after: List<HistoryAction> = emptyList()
): SentinelTransition {
    val (settled, moves) = when {
        !state.started -> state to emptyList<HistoryAction>()
        state.handlersEnabled && state.phase == SentinelPhase.IDLE ->
            state.copy(phase = SentinelPhase.ARMED) to listOf(HistoryAction.PUSH_SENTINEL)
        !state.handlersEnabled && state.phase == SentinelPhase.ARMED ->
            state.copy(phase = SentinelPhase.RETIRING) to listOf(HistoryAction.GO_BACK)
        else -> state to emptyList<HistoryAction>()
    }
    return SentinelTransition(settled, before + moves + after)
}
