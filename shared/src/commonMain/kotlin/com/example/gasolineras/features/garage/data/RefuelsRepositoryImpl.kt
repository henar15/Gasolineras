package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.database.reading
import com.example.gasolineras.core.database.writing
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.RefuelsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RefuelsRepositoryImpl(private val dao: RefuelDao) : RefuelsRepository {

    override val items: Flow<List<Refuel>> = dao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .reading("refuels") { emptyList() }

    override suspend fun add(refuel: Refuel) = writing { dao.insert(refuel.toEntity()) }

    override suspend fun delete(id: String) = writing { dao.delete(id) }
}
