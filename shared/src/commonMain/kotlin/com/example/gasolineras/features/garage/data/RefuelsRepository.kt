package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.data.PersistentList
import com.example.gasolineras.core.domain.Refuel

class RefuelsRepository(directoryPath: String) :
    PersistentList<Refuel>(directoryPath, "repostajes.json", Refuel.serializer()) {

    fun add(refuel: Refuel) = change { (it + refuel).sortedByDescending { r -> r.dateMs } }

    fun delete(id: Long) = change { items -> items.filterNot { it.id == id } }
}
