package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.Refuel

class RefuelsRepository(directoryPath: String) :
    PersistentList<Refuel>(directoryPath, "repostajes.json", Refuel.serializer()) {

    fun add(refuel: Refuel) = change { (it + refuel).sortedByDescending { r -> r.dateMs } }

    fun delete(id: Long) = change { items -> items.filterNot { it.id == id } }
}
