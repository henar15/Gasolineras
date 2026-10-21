package com.example.gasolineras.core.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.asString

/**
 * Shows [error] once in [snackbar] and then calls [onDismiss] so the screen's state forgets it (the result of a failed
 * action is state, not a one-off event).
 */
@Composable
fun ErrorSnackbarEffect(error: AppError?, snackbar: SnackbarHostState, onDismiss: () -> Unit) {
    val text = error?.asString()
    val currentOnShown by rememberUpdatedState(onDismiss)
    LaunchedEffect(error) {
        if (text != null) {
            snackbar.showSnackbar(text)
            currentOnShown()
        }
    }
}
