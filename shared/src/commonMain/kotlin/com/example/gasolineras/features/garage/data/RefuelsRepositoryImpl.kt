package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.data.PersistentList
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.features.garage.domain.RefuelsRepository

class RefuelsRepositoryImpl(directoryPath: String) :
    PersistentList<Refuel>(directoryPath, "refuels.json", Refuel.serializer()),
    RefuelsRepository {

    override fun add(refuel: Refuel) = change { (it + refuel).sortedByDescending { r -> r.dateMs } }

    override fun delete(id: String) = change { items -> items.filterNot { it.id == id } }
}
