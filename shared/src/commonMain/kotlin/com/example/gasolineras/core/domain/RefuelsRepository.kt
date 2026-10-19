package com.example.gasolineras.core.domain

/** The refuels the user has recorded, most recent first. */
interface RefuelsRepository : ReloadableList<Refuel> {
    fun add(refuel: Refuel)

    fun delete(id: String)
}
