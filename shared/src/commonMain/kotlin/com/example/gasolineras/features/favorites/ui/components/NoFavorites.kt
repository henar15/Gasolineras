package com.example.gasolineras.features.favorites.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.gasolineras.core.theme.components.EmptyState
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.favorites_empty_body
import com.example.gasolineras.resources.favorites_empty_title
import com.example.gasolineras.resources.favorites_explore
import org.jetbrains.compose.resources.stringResource

/** Empty state: what this is and how to start (favorites are marked in the detail). */
@Composable
internal fun NoFavorites(onExplore: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        icon = Icons.Filled.FavoriteBorder,
        title = stringResource(Res.string.favorites_empty_title),
        body = stringResource(Res.string.favorites_empty_body),
        actionLabel = stringResource(Res.string.favorites_explore),
        onAction = onExplore,
        modifier = modifier
    )
}
