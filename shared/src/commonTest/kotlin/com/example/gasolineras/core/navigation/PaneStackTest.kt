package com.example.gasolineras.core.navigation

import com.example.gasolineras.core.domain.FuelType
import kotlin.test.Test
import kotlin.test.assertEquals

/** Observation 8: with two panes the detail of the right pane is an entry of the back stack, right above Explore. */
class PaneStackTest {
    private val explore = listOf(Route.Explore)

    @Test
    fun `given two panes and a selected station when syncing then its detail sits above Explore`() {
        assertEquals(listOf(Route.Explore, Route.Detail("x")), paneStackFor(explore, paneId = "x", twoPanes = true))
    }

    @Test
    fun `given two panes and no selection when syncing then only Explore is left`() {
        val stack = listOf(Route.Explore, Route.Detail("x"))
        assertEquals(explore, paneStackFor(stack, paneId = null, twoPanes = true))
    }

    @Test
    fun `given another station selected when syncing then its detail replaces the old one instead of piling up`() {
        val stack = listOf(Route.Explore, Route.Detail("x"))
        assertEquals(listOf(Route.Explore, Route.Detail("y")), paneStackFor(stack, paneId = "y", twoPanes = true))
    }

    @Test
    fun `given the same station when syncing then the entry is kept with its fuel`() {
        val stack = listOf(Route.Explore, Route.Detail("x", FuelType.DIESEL_A))
        assertEquals(stack, paneStackFor(stack, paneId = "x", twoPanes = true))
    }

    @Test
    fun `given one pane when syncing then the pane detail leaves the stack because the sheet shows it`() {
        val stack = listOf(Route.Explore, Route.Detail("x"))
        assertEquals(explore, paneStackFor(stack, paneId = "x", twoPanes = false))
        assertEquals(explore, paneStackFor(explore, paneId = "x", twoPanes = false))
    }

    @Test
    fun `given another screen above Explore when syncing then the stack is not touched`() {
        val favorites = listOf(Route.Explore, Route.Favorites)
        val chain = listOf(Route.Explore, Route.Favorites, Route.Detail("z"))
        val tool = listOf(Route.Explore, Route.Detail("x"), Route.Detail("y"))
        assertEquals(favorites, paneStackFor(favorites, paneId = "x", twoPanes = true))
        assertEquals(chain, paneStackFor(chain, paneId = null, twoPanes = false))
        assertEquals(tool, paneStackFor(tool, paneId = "x", twoPanes = true))
    }

    private val route = Route.RoutePlanner(FuelType.GASOLINE_95_E5)

    @Test
    fun `given two panes and a detail beside the route when opening another then it replaces the detail`() {
        // GIVEN
        val stack = listOf(Route.Explore, route, Route.Detail("x", FuelType.GASOLINE_95_E5))

        // WHEN
        val next = detailOverList(stack, Route.Detail("y", FuelType.GASOLINE_95_E5), twoPanes = true)

        // THEN
        assertEquals(listOf(Route.Explore, route, Route.Detail("y", FuelType.GASOLINE_95_E5)), next)
    }

    @Test
    fun `given two panes and only the route when opening a detail then it goes on top`() {
        val next = detailOverList(listOf(Route.Explore, route), Route.Detail("y"), twoPanes = true)

        assertEquals(listOf(Route.Explore, route, Route.Detail("y")), next)
    }

    @Test
    fun `given one pane and a detail over the route when opening another then it piles up`() {
        // GIVEN: on a phone the detail is a full screen and back must return to the previous one
        val stack = listOf(Route.Explore, route, Route.Detail("x"))

        // WHEN
        val next = detailOverList(stack, Route.Detail("y"), twoPanes = false)

        // THEN
        assertEquals(stack + Route.Detail("y"), next)
    }

    @Test
    fun `given two panes and a detail opened from another detail when opening one then it piles up`() {
        // GIVEN: the detail below is not the pane of a list
        val stack = listOf(Route.Explore, route, Route.Detail("x"), Route.Detail("y"))

        // WHEN
        val next = detailOverList(stack, Route.Detail("z"), twoPanes = true)

        // THEN
        assertEquals(stack + Route.Detail("z"), next)
    }
}
