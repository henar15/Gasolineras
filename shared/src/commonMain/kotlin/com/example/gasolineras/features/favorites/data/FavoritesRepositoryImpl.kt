package com.example.gasolineras.features.favorites.data

import com.example.gasolineras.core.data.PersistentList
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.features.favorites.domain.Favorite
import com.example.gasolineras.features.favorites.domain.FavoritesRepository

class FavoritesRepositoryImpl(directoryPath: String) :
    PersistentList<Favorite>(directoryPath, "favorites.json", Favorite.serializer()),
    FavoritesRepository {

    override fun toggle(station: Station, fuel: FuelType) = change { items ->
        if (items.any { it.id == station.id }) {
            items.filterNot { it.id == station.id }
        } else {
            items + Favorite(
                id = station.id,
                name = station.brandLabel.ifBlank { "Gasolinera" },
                locality = station.locality,
                provinceId = station.provinceId,
                fuel = fuel
            )
        }
    }

    override fun removeItem(id: String) = change { items -> items.filterNot { it.id == id } }

    override fun refresh(favorite: Favorite) = change { items ->
        items.map { if (it.id == favorite.id) favorite else it }
    }
}
