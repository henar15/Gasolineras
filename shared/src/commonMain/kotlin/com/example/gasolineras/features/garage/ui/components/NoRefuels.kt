package com.example.gasolineras.features.garage.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.components.EmptyState
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_refuels_first
import com.example.gasolineras.resources.refuels_empty
import com.example.gasolineras.resources.refuels_empty_title
import org.jetbrains.compose.resources.stringResource

/** Empty state of the refuels: what they are for, and the button that records the first one. */
@Composable
internal fun NoRefuels(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        icon = AppIcons.Pump,
        title = stringResource(Res.string.refuels_empty_title),
        body = stringResource(Res.string.refuels_empty),
        actionLabel = stringResource(Res.string.garage_refuels_first),
        onAction = onAdd,
        modifier = modifier
    )
}
