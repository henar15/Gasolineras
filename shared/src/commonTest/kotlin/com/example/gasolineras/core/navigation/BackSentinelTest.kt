package com.example.gasolineras.core.navigation

import com.example.gasolineras.core.navigation.HistoryAction.DISPATCH_BACK
import com.example.gasolineras.core.navigation.HistoryAction.GO_BACK
import com.example.gasolineras.core.navigation.HistoryAction.PUSH_SENTINEL
import com.example.gasolineras.core.navigation.HistoryAction.UNMARK_CURRENT
import com.example.gasolineras.core.navigation.SentinelPhase.ARMED
import com.example.gasolineras.core.navigation.SentinelPhase.IDLE
import com.example.gasolineras.core.navigation.SentinelPhase.RETIRING
import kotlin.test.Test
import kotlin.test.assertEquals

class BackSentinelTest {

    @Test
    fun `given a plain entry and nothing open when the bridge starts then the history is left alone`() {
        // GIVEN
        val state = SentinelState()

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.Started(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(running(IDLE, handlersEnabled = false)), result)
    }

    @Test
    fun `given a reload on a sentinel when the bridge starts then the entry is unmarked without going back`() {
        // GIVEN: the entry below belongs to the previous document; going back to it would load the app again
        val state = SentinelState()

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.Started(onSentinel = true))

        // THEN
        assertEquals(SentinelTransition(running(IDLE, handlersEnabled = false), listOf(UNMARK_CURRENT)), result)
    }

    @Test
    fun `given nothing open when a back handler is enabled then one sentinel is pushed`() {
        // GIVEN
        val state = running(IDLE, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(running(ARMED, handlersEnabled = true), listOf(PUSH_SENTINEL)), result)
    }

    @Test
    fun `given an armed sentinel when the handlers are reported enabled again then no other sentinel is pushed`() {
        // GIVEN
        val state = running(ARMED, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(state), result)
    }

    @Test
    fun `given steps left when the user pops the sentinel then a new one is pushed and one step is dispatched`() {
        // GIVEN: the UI has not recomposed yet, so the dispatcher still reports enabled handlers
        val state = running(ARMED, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN: pushed first, so a handler that turns off while dispatching retires a sentinel that exists
        assertEquals(
            SentinelTransition(running(ARMED, handlersEnabled = true), listOf(PUSH_SENTINEL, DISPATCH_BACK)),
            result
        )
    }

    @Test
    fun `given an armed sentinel when the last handler turns off then the sentinel is retired`() {
        // GIVEN: back or Escape closed the last step and the UI recomposed
        val state = running(ARMED, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = false))

        // THEN
        assertEquals(SentinelTransition(running(RETIRING, handlersEnabled = false), listOf(GO_BACK)), result)
    }

    @Test
    fun `given the sentinel is retiring when its popstate arrives then nothing is dispatched`() {
        // GIVEN
        val state = running(RETIRING, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(running(IDLE, handlersEnabled = false)), result)
    }

    @Test
    fun `given the sentinel is retiring when a handler is enabled then nothing is pushed until its popstate`() {
        // GIVEN
        val state = running(RETIRING, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(running(RETIRING, handlersEnabled = true)), result)
    }

    @Test
    fun `given a handler enabled while retiring when the popstate arrives then a new sentinel is pushed`() {
        // GIVEN
        val state = running(RETIRING, handlersEnabled = true)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(running(ARMED, handlersEnabled = true), listOf(PUSH_SENTINEL)), result)
    }

    @Test
    fun `given the sentinel was retired when the user goes forward onto it then it is retired again`() {
        // GIVEN: nothing open and the old sentinel is the forward entry
        val state = running(IDLE, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = true))

        // THEN: forward reopens nothing
        assertEquals(SentinelTransition(running(RETIRING, handlersEnabled = false), listOf(GO_BACK)), result)
    }

    @Test
    fun `given no sentinel when a popstate arrives then nothing is dispatched`() {
        // GIVEN
        val state = running(IDLE, handlersEnabled = false)

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.PopState(onSentinel = false))

        // THEN
        assertEquals(SentinelTransition(state), result)
    }

    @Test
    fun `given the bridge is not attached when a handler is enabled then the history is left alone`() {
        // GIVEN
        val state = SentinelState()

        // WHEN
        val result = reduceSentinel(state, SentinelEvent.HandlersChanged(enabled = true))

        // THEN
        assertEquals(SentinelTransition(SentinelState(handlersEnabled = true)), result)
    }

    @Test
    fun `given the editor over the garage when back is pressed twice then two steps close and the sentinel is retired`() {
        // GIVEN: Explore, then My car, then the profile editor; the dispatcher reports handlers once they are composed
        val events = listOf(
            SentinelEvent.Started(onSentinel = false),
            SentinelEvent.HandlersChanged(enabled = true),
            // back (editor to My car; handlers stay enabled, no report), back (My car to Explore)
            SentinelEvent.PopState(onSentinel = false),
            SentinelEvent.PopState(onSentinel = false),
            // Explore with nothing open: the last handler turns off and the retirement's popstate arrives
            SentinelEvent.HandlersChanged(enabled = false),
            SentinelEvent.PopState(onSentinel = false)
        )

        // WHEN
        val result = events.fold(SentinelTransition(SentinelState())) { acc, event ->
            val next = reduceSentinel(acc.state, event)
            SentinelTransition(next.state, acc.actions + next.actions)
        }

        // THEN: two steps, no sentinel left, so a third back leaves the app
        assertEquals(
            SentinelTransition(
                running(IDLE, handlersEnabled = false),
                listOf(PUSH_SENTINEL, PUSH_SENTINEL, DISPATCH_BACK, PUSH_SENTINEL, DISPATCH_BACK, GO_BACK)
            ),
            result
        )
    }

    private fun running(phase: SentinelPhase, handlersEnabled: Boolean) =
        SentinelState(phase = phase, handlersEnabled = handlersEnabled, started = true)
}
