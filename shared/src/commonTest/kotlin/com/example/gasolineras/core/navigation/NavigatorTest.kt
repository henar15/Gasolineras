package com.example.gasolineras.core.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.gasolineras.core.domain.FuelType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Observation 8: with two panes "back" closes the pane's detail first, and only then leaves Explore. */
class NavigatorTest {
    private fun navigatorOn(vararg routes: Route): Pair<Navigator, NavBackStack<NavKey>> {
        val stack = NavBackStack<NavKey>(*routes)
        return Navigator(stack) to stack
    }

    @Test
    fun `given the pane detail on screen when back is pressed then it closes and the selection is cleared`() {
        // GIVEN
        val (navigator, stack) = navigatorOn(Route.Explore, Route.Detail("x"))
        var cleared = false

        // WHEN
        navigator.backClearingPane { cleared = true }

        // THEN
        assertEquals(listOf<NavKey>(Route.Explore), stack.toList())
        assertTrue(cleared)
    }

    @Test
    fun `given a detail opened from another screen when back is pressed then the selection is kept`() {
        val (navigator, stack) = navigatorOn(Route.Explore, Route.Favorites, Route.Detail("x"))
        var cleared = false

        navigator.backClearingPane { cleared = true }

        assertEquals(listOf<NavKey>(Route.Explore, Route.Favorites), stack.toList())
        assertFalse(cleared)
    }

    @Test
    fun `given a selection with two panes when the stack follows it then the detail is added once`() {
        val (navigator, stack) = navigatorOn(Route.Explore)

        navigator.followSelection("x", twoPanes = true)
        navigator.followSelection("x", twoPanes = true)

        assertEquals(listOf<NavKey>(Route.Explore, Route.Detail("x")), stack.toList())
    }

    @Test
    fun `given the pane detail when the window narrows then it leaves the stack for the sheet`() {
        val (navigator, stack) = navigatorOn(Route.Explore, Route.Detail("x"))

        navigator.followSelection("x", twoPanes = false)

        assertEquals(listOf<NavKey>(Route.Explore), stack.toList())
    }

    @Test
    fun `given two panes and a detail beside the route when another station is opened then it takes its place`() {
        // GIVEN
        val route = Route.RoutePlanner(FuelType.LPG)
        val (navigator, stack) = navigatorOn(Route.Explore, route, Route.Detail("x"))

        // WHEN
        navigator.showDetail(Route.Detail("y"), twoPanes = true)

        // THEN
        assertEquals(listOf<NavKey>(Route.Explore, route, Route.Detail("y")), stack.toList())
    }
}
