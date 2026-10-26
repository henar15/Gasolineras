package com.example.gasolineras.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.browser.window
import org.w3c.dom.events.Event

/**
 * Connects the browser's back and forward buttons to the navigationevent dispatcher that Navigation 3 and HandleBack
 * share (D10, option B; docs/refactor/spikes/r7-atras.md). Called once in Main.kt, inside ComposeViewport, before App.
 */
@Composable
fun BrowserBackBridge() {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    DisposableEffect(dispatcher) {
        val input = BrowserBackInput()
        dispatcher?.addInput(input)
        onDispose { dispatcher?.removeInput(input) }
    }
}

/** The dispatcher's input for the browser: feeds [reduceSentinel] and carries out its actions. No URLs. */
private class BrowserBackInput : NavigationEventInput() {
    private var state = SentinelState()
    private val onPopState: (Event) -> Unit = { handle(SentinelEvent.PopState(onSentinel = currentEntryIsSentinel())) }

    override fun onAdded(dispatcher: NavigationEventDispatcher) {
        window.addEventListener("popstate", onPopState)
        handle(SentinelEvent.Started(onSentinel = currentEntryIsSentinel()))
    }

    override fun onRemoved() {
        window.removeEventListener("popstate", onPopState)
        handle(SentinelEvent.Stopped)
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        handle(SentinelEvent.HandlersChanged(hasEnabledHandlers))
    }

    // The state is stored before acting: if an action makes the dispatcher call back, it finds the new state.
    private fun handle(event: SentinelEvent) {
        val transition = reduceSentinel(state, event)
        state = transition.state
        transition.actions.forEach(::perform)
    }

    private fun perform(action: HistoryAction) {
        when (action) {
            HistoryAction.PUSH_SENTINEL -> pushSentinelEntry()
            HistoryAction.UNMARK_CURRENT -> unmarkCurrentEntry()
            HistoryAction.GO_BACK -> window.history.back()
            HistoryAction.DISPATCH_BACK -> dispatchOnBackCompleted()
        }
    }
}

// The marker in history.state tells this app's sentinel entries apart, also after a reload.
@OptIn(ExperimentalWasmJsInterop::class)
private fun currentEntryIsSentinel(): Boolean =
    js("window.history.state != null && window.history.state.gasolinerasBack === true")

@OptIn(ExperimentalWasmJsInterop::class)
private fun pushSentinelEntry(): Unit = js("window.history.pushState({ gasolinerasBack: true }, '')")

@OptIn(ExperimentalWasmJsInterop::class)
private fun unmarkCurrentEntry(): Unit = js("window.history.replaceState(null, '')")
