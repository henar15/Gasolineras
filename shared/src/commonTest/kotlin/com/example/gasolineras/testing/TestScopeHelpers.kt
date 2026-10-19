package com.example.gasolineras.testing

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

/**
 * A state built with `WhileSubscribed` is only fresh while someone collects it: this keeps a collector alive for the
 * rest of the test so [StateFlow.value] can be read after any event.
 */
fun <T> TestScope.keepHot(state: StateFlow<T>): StateFlow<T> {
    backgroundScope.launch { state.collect {} }
    return state
}
