package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.StorageOwnership
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeStorageOwnership(heldElsewhere: Boolean = false) : StorageOwnership {
    private val state = MutableStateFlow(heldElsewhere)
    override val heldElsewhere: StateFlow<Boolean> = state

    /** Another tab opens the app and takes the database. */
    fun takenByAnotherTab() {
        state.value = true
    }
}
