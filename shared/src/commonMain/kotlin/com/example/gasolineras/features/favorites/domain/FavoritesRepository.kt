package com.example.gasolineras.features.favorites.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.ReloadableList
import com.example.gasolineras.core.domain.Station

/** The stations the user follows. */
interface FavoritesRepository : ReloadableList<Favorite> {
    /** Adds the station as a favorite or removes it if it already is one. */
    fun toggle(station: Station, fuel: FuelType)

    fun removeItem(id: String)

    fun refresh(favorite: Favorite)
}
