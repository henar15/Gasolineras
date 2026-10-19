package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.ReloadableList

/** The refuels the user has recorded, most recent first. */
interface RefuelsRepository : ReloadableList<Refuel> {
    fun add(refuel: Refuel)

    fun delete(id: String)
}
