package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * Whether this copy of the app can use the user's saved data. On web only one browser tab can open the database
 * (opfs-sahpool); on Android and iOS there is a single process and it is always this one.
 */
interface StorageOwnership {
    /** true while another tab of the app holds the database: this one can neither read nor save the user's data. */
    val heldElsewhere: StateFlow<Boolean>
}
