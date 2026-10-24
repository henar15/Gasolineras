package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.StorageOwnership
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Android and iOS: one process opens the database, so nobody else ever holds it. */
object SoleStorageOwner : StorageOwnership {
    override val heldElsewhere: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()
}
