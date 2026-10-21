package com.example.gasolineras.features.favorites.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FuelType

/** A favorite as it is stored. It does not leave the data layer: the domain sees [Favorite]. */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val name: String,
    val locality: String,
    val provinceId: String,
    val fuel: FuelType,
    val threshold: Double?,
    val notified: Boolean
)

fun FavoriteEntity.toDomain() = Favorite(id, name, locality, provinceId, fuel, threshold, notified)

fun Favorite.toEntity() = FavoriteEntity(id, name, locality, provinceId, fuel, threshold, notified)
