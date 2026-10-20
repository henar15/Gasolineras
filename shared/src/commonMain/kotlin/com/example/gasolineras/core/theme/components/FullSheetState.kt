package com.example.gasolineras.core.theme.components

import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable

/**
 * State for a modal sheet that opens straight to its full height (no half-open stop): it starts hidden, so the
 * `ModalBottomSheet` animates it in, and it can only be fully open or hidden. It is what
 * `rememberModalBottomSheetState(skipPartiallyExpanded = true)` used to be.
 */
@Composable
fun rememberFullSheetState(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
)
