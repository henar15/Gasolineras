package com.example.gasolineras.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_cancel
import com.example.gasolineras.resources.action_save
import com.example.gasolineras.resources.profile_changes_title
import com.example.gasolineras.resources.profile_name
import com.example.gasolineras.resources.profile_new_title
import com.example.gasolineras.resources.profile_restore
import com.example.gasolineras.resources.profile_save_choose
import com.example.gasolineras.resources.profile_save_new_menu
import com.example.gasolineras.resources.profile_update_current
import com.example.gasolineras.resources.profile_update_other_menu
import com.example.gasolineras.resources.profile_update_other_text
import com.example.gasolineras.resources.profile_update_other_title
import org.jetbrains.compose.resources.stringResource

/**
 * "Unsaved changes" pill under the fuel chips when the search departs from the active profile. Restore goes back to
 * the profile; Save opens a menu (update the current one, another one or create one). When saved it is no longer
 * modified and the bar leaves on its own.
 */
@Composable
fun ProfileChangesBar(
    visible: Boolean,
    active: VehicleProfile,
    others: List<VehicleProfile>,
    onRestore: () -> Unit,
    onRefresh: (id: String) -> Unit,
    onSaveAsNew: (name: String, type: VehicleType) -> Unit,
    modifier: Modifier = Modifier
) {
    val texts = LocalFormatTexts.current
    val expressive = remember { MotionScheme.expressive() }
    val haptics = rememberHaptics()
    var menuOpen by remember { mutableStateOf(false) }
    var otherDialog by rememberSaveable { mutableStateOf(false) }
    var newDialog by rememberSaveable { mutableStateOf(false) }
    val chooseLabel = stringResource(Res.string.profile_save_choose)
    val changesDescription = stringResource(Res.string.profile_changes_title)

    Box(modifier) {
    // Enters and leaves from above (from under the chips): expressive spatial on entering, fast effects on leaving.
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(expressive.fastSpatialSpec()) { -it } + fadeIn(expressive.defaultEffectsSpec()),
        exit = slideOutVertically(expressive.fastEffectsSpec()) { -it } + fadeOut(expressive.fastEffectsSpec())
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 48.dp)
                    .floatingGlass(CircleShape, 3.dp)
                    .padding(start = 16.dp, end = 4.dp)
            ) {
                Text(
                    stringResource(Res.string.profile_changes_title),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        // The notice below reads it: here it would be repeated.
                        .clearAndSetSemantics {}
                )
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = {
                    haptics.toggle(false)
                    onRestore()
                }) { Text(stringResource(Res.string.profile_restore), maxLines = 1) }
                Box {
                    FilledTonalButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.semantics { onClick(label = chooseLabel, action = null) }
                    ) { Text(stringResource(Res.string.action_save), maxLines = 1) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(Res.string.profile_update_current, texts.profileName(active.name)))
                            },
                            onClick = {
                                menuOpen = false
                                haptics.confirm()
                                onRefresh(active.id)
                            }
                        )
                        if (others.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.profile_update_other_menu)) },
                                onClick = {
                                    menuOpen = false
                                    otherDialog = true
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.profile_save_new_menu)) },
                            onClick = {
                                menuOpen = false
                                newDialog = true
                            }
                        )
                    }
                }
            }
        }
    }
    // Notice for TalkBack: a node that is always composed (and with a size, or the accessibility tree discards it)
    // and whose text changes when the bar appears. A liveRegion inside the AnimatedVisibility is born with the bar
    // and is not announced.
    Box(
        Modifier
            .size(1.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = if (visible) changesDescription else ""
            }
    )
    }

    if (otherDialog) {
        AlertDialog(
            onDismissRequest = { otherDialog = false },
            title = { Text(stringResource(Res.string.profile_update_other_title)) },
            text = {
                Column {
                    Text(
                        stringResource(Res.string.profile_update_other_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    others.forEach { p ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) {
                                    // A second tap while the dialog closes does not save twice.
                                    if (!otherDialog) return@clickable
                                    otherDialog = false
                                    haptics.confirm()
                                    onRefresh(p.id)
                                }
                                .padding(horizontal = 4.dp)
                        ) {
                            Icon(iconOf(p.type), contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                texts.profileName(p.name),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { otherDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    if (newDialog) {
        NewProfileDialog(
            initialType = active.type,
            onSave = { name, type ->
                // A second tap while the dialog closes does not create another profile.
                if (!newDialog) return@NewProfileDialog
                newDialog = false
                haptics.confirm()
                onSaveAsNew(name, type)
            },
            onClose = { newDialog = false }
        )
    }
}

@Composable
private fun NewProfileDialog(
    initialType: VehicleType,
    onSave: (String, VehicleType) -> Unit,
    onClose: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(initialType) }
    val valid = name.isNotBlank()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.profile_new_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_PROFILE_NAME_LENGTH) },
                    label = { Text(stringResource(Res.string.profile_name)) },
                    supportingText = { Text("${name.length}/$MAX_PROFILE_NAME_LENGTH") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                // As in the editor: single choice (RadioButton inside a group for TalkBack).
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.selectableGroup()
                ) {
                    VehicleType.entries.forEach { t ->
                        FuelChip(
                            text = labelOf(t),
                            selectedItem = type == t,
                            overMap = false,
                            followWhenMarked = false,
                            onClick = { type = t }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSave(name.trim(), type) }) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.action_cancel)) } }
    )
}
