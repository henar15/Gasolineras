package com.example.gasolineras.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * The back stack the Explore selection asks for (observation 8). With two panes, the detail of the right pane is the
 * [Route.Detail] right above [Route.Explore], so "back" closes it before leaving; with one pane that entry goes, since
 * the sheet shows the detail. Only a stack that is Explore, or Explore with its pane detail, is changed: any other
 * screen on top (favorites, route, garage, a detail opened from them) belongs to its own navigation.
 *
 * @param paneId the station whose detail the right pane shows, or null for the empty pane.
 */
internal fun paneStackFor(stack: List<NavKey>, paneId: String?, twoPanes: Boolean): List<NavKey> {
    val paneDetail = stack.getOrNull(1) as? Route.Detail
    val onlyExplore = stack.size == 1 || (stack.size == 2 && paneDetail != null)
    if (stack.firstOrNull() != Route.Explore || !onlyExplore) return stack
    return when {
        !twoPanes || paneId == null -> listOf(Route.Explore)
        paneDetail?.stationId == paneId -> stack
        else -> listOf(Route.Explore, Route.Detail(paneId))
    }
}

/**
 * The back stack after opening [detail] from a list that is a pane of its own (the route). With two panes the detail
 * beside the list is replaced, so tapping another station changes the right pane instead of piling details up; with
 * one pane, or when the detail on top is not the one beside the list, it goes on top as usual.
 */
internal fun detailOverList(stack: List<NavKey>, detail: Route.Detail, twoPanes: Boolean): List<NavKey> {
    val besideList = stack.lastOrNull() is Route.Detail && stack.getOrNull(stack.size - 2) is Route.RoutePlanner
    return if (twoPanes && besideList) stack.dropLast(1) + detail else stack + detail
}
