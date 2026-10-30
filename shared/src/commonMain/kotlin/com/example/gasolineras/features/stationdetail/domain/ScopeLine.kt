package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.ZonePosition

/** How the detail writes where a price stands in one scope (nearby or in the province). */
sealed interface ScopeLine {
    /** "The cheapest of the [total]". */
    data class Cheapest(val total: Int) : ScopeLine

    /** "Tied with [others] more: the cheapest of the [total]". */
    data class TiedCheapest(val others: Int, val total: Int) : ScopeLine

    /** "[rank]th of [total]". */
    data class Ranked(val rank: Int, val total: Int) : ScopeLine
}

/** The nearby sentence: the cheapest (alone or tied) or its position among the stations loaded nearby. */
fun scopeLine(position: ZonePosition): ScopeLine = when {
    position.rank > 1 -> ScopeLine.Ranked(position.rank, position.total)
    position.tiedWith > 0 -> ScopeLine.TiedCheapest(position.tiedWith, position.total)
    else -> ScopeLine.Cheapest(position.total)
}

/** The province sentence, from the comparison's rank (ties already share it); null when the station is not ranked. */
fun provinceLine(rank: Int?, total: Int): ScopeLine? = when (rank) {
    null -> null
    1 -> ScopeLine.Cheapest(total)
    else -> ScopeLine.Ranked(rank, total)
}
