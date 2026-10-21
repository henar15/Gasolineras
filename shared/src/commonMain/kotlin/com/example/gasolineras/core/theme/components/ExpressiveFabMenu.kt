package com.example.gasolineras.core.theme.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.favorites_title
import com.example.gasolineras.resources.menu_garage
import com.example.gasolineras.resources.menu_lpg
import com.example.gasolineras.resources.menu_route
import com.example.gasolineras.resources.menu_tools
import com.example.gasolineras.resources.menu_tools_close
import com.example.gasolineras.resources.settings_title
import com.example.gasolineras.resources.state_closed
import com.example.gasolineras.resources.state_open
import org.jetbrains.compose.resources.stringResource

private data class MenuAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * Tools FAB (M3 Expressive). The shape, the + → × icon, the stagger and the semantics are supplied by the component.
 * System back is handled by the screen (HandleBack in cascade). The actions do NOT close the menu: whoever passes
 * them does, to tell "choose" apart from "cancel".
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onGarage: () -> Unit,
    onRouteMode: () -> Unit,
    onFavorites: () -> Unit,
    onLpg: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    val toolsLabel = stringResource(Res.string.menu_tools)
    val openLabel = stringResource(Res.string.state_open)
    val closedLabel = stringResource(Res.string.state_closed)
    // From top to bottom; the most used is closest to the FAB.
    val actions = listOf(
        MenuAction(stringResource(Res.string.settings_title), Icons.Filled.Settings, onSettings),
        MenuAction(stringResource(Res.string.menu_lpg), AppIcons.Pump, onLpg),
        MenuAction(stringResource(Res.string.menu_garage), AppIcons.DirectionsCar, onGarage),
        MenuAction(stringResource(Res.string.menu_route), AppIcons.Directions, onRouteMode),
        MenuAction(stringResource(Res.string.favorites_title), Icons.Filled.Favorite, onFavorites)
    )
    FloatingActionButtonMenu(
        expanded = expanded,
        modifier = modifier,
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = {
                    haptics.toggle(it)
                    onExpandedChange(it)
                },
                modifier = Modifier.semantics {
                    contentDescription = toolsLabel
                    stateDescription = if (expanded) openLabel else closedLabel
                }
            ) {
                val icon by remember {
                    derivedStateOf { if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.Add }
                }
                Icon(
                    painter = rememberVectorPainter(icon),
                    contentDescription = null,
                    modifier = Modifier.animateIcon({ checkedProgress })
                )
            }
        }
    ) {
        actions.forEach { action ->
            FloatingActionButtonMenuItem(
                onClick = action.onClick,
                // Icon at the end: with items aligned to the right, the icons form a column. The component always
                // paints `icon` before the text, so it goes inside `text`.
                icon = {},
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(action.label)
                        Icon(action.icon, contentDescription = null)
                    }
                }
            )
        }
    }
}

/** Dims the map and the sheet with the menu open; tapping outside closes it. */
@Composable
fun MenuScrim(visible: Boolean, onClose: () -> Unit) {
    val closeLabel = stringResource(Res.string.menu_tools_close)
    val motion = MaterialTheme.motionScheme
    val haptics = rememberHaptics()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(motion.fastEffectsSpec()),
        exit = fadeOut(motion.fastEffectsSpec())
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptics.toggle(false)
                    onClose()
                }
                .semantics { contentDescription = closeLabel }
        )
    }
}
