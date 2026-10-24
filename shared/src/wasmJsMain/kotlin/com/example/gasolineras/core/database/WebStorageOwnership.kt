package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.StorageOwnership
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Web: opfs-sahpool lets one tab open the database. The first tab to get the Web Lock owns it until it closes; any other
 * tab learns it at once ([heldElsewhere]) and, when the owner closes, reloads to take over: its worker cannot recover
 * on its own (worker.js keeps the first initialisation error).
 */
internal class WebStorageOwnership : StorageOwnership {
    private val state = MutableStateFlow(false)
    override val heldElsewhere: StateFlow<Boolean> = state.asStateFlow()

    init {
        claimDatabaseLock(onHeldElsewhere = { state.value = true }, onReleasedElsewhere = ::reloadPage)
    }
}

// The parameters are read by the JavaScript body, which detekt cannot see. The lock is never released by this tab:
// the never-ending promise keeps it until the tab closes. Without the API the tab counts as the owner (as before D8).
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun claimDatabaseLock(onHeldElsewhere: () -> Unit, onReleasedElsewhere: () -> Unit): Unit = js(
    """{
    if (navigator.locks) {
        navigator.locks.request("gasolineras-db", { ifAvailable: true }, function (lock) {
            if (lock === null) {
                onHeldElsewhere();
                navigator.locks.request("gasolineras-db", function () {
                    onReleasedElsewhere();
                    return new Promise(function () {});
                });
                return undefined;
            }
            return new Promise(function () {});
        });
    }
}"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun reloadPage(): Unit = js("window.location.reload()")
