package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.ExplorationRepository
import com.example.gasolineras.core.domain.ExplorationSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ExplorationRepositoryImpl : ExplorationRepository {
    private val current = MutableStateFlow(ExplorationSnapshot())

    override val snapshot: StateFlow<ExplorationSnapshot> = current.asStateFlow()

    override fun publish(snapshot: ExplorationSnapshot) {
        current.value = snapshot
    }
}
