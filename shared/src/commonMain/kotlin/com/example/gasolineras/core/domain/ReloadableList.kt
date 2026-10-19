package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.StateFlow

/** A list the user owns, observable and re-readable (a background job may have changed it). */
interface ReloadableList<T> {
    val items: StateFlow<List<T>>

    /** Reads the stored list again. */
    fun reload()
}
