package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.Favorite
import com.example.gasolineras.domain.model.Station

class FavoritesRepository(directoryPath: String) :
    PersistentList<Favorite>(directoryPath, "favoritas.json", Favorite.serializer()) {

    fun toggle(station: Station, fuel: FuelType) = change { items ->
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

    fun removeItem(id: String) = change { items -> items.filterNot { it.id == id } }

    fun refresh(favorite: Favorite) = change { items ->
        items.map { if (it.id == favorite.id) favorite else it }
    }
}
