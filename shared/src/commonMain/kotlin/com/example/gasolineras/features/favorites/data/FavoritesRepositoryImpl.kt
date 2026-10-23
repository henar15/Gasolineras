package com.example.gasolineras.features.favorites.data

import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.database.reading
import com.example.gasolineras.core.database.writing
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FavoritesRepository
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FavoritesRepositoryImpl(
    private val dao: FavoriteDao,
    monitor: ReadFailureMonitor = ReadFailureMonitor()
) : FavoritesRepository {

    override val items: Flow<List<Favorite>> = dao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .reading("favorites", monitor) { emptyList() }

    override suspend fun toggle(station: Station, fuel: FuelType) = writing {
        val favorite = Favorite(
            id = station.id,
            name = station.brandLabel.ifBlank { GENERIC_NAME },
            locality = station.locality,
            provinceId = station.provinceId,
            fuel = fuel
        )
        dao.toggle(favorite.toEntity())
    }

    override suspend fun removeItem(id: String) = writing { dao.delete(id) }

    override suspend fun refresh(favorite: Favorite) = writing { dao.update(favorite.toEntity()) }

    private companion object {
        const val GENERIC_NAME = "Gasolinera"
    }
}
