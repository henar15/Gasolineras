package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.iconOf
import com.example.gasolineras.core.ui.components.profileSummary
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_add_car
import com.example.gasolineras.resources.garage_edit_description
import com.example.gasolineras.resources.garage_profiles_title
import org.jetbrains.compose.resources.stringResource

/** All the profiles: tapping one activates it, the pencil edits it and at the end another is added. */
@Composable
internal fun ProfilesCard(profiles: Profiles, onChoose: (String) -> Unit, onEdit: (String?) -> Unit) {
    val texts = LocalFormatTexts.current
    val haptics = rememberHaptics()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(vertical = Spacing.item)) {
            Text(
                text = stringResource(Res.string.garage_profiles_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.padding(horizontal = Spacing.card, vertical = Spacing.item)
            )
            Column(Modifier.selectableGroup()) {
                profiles.items.forEach { p ->
                    val chosen = p.id == profiles.activeId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .selectable(
                                selected = chosen,
                                role = Role.RadioButton,
                                onClick = {
                                    if (!chosen) {
                                        haptics.selection()
                                        onChoose(p.id)
                                    }
                                }
                            )
                            .padding(start = Spacing.card, end = Spacing.tight)
                    ) {
                        Icon(iconOf(p.type), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(Spacing.card))
                        Column(Modifier.weight(1f).padding(vertical = Spacing.item)) {
                            Text(
                                texts.profileName(p.name),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                profileSummary(p),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // The whole row is the control; the radio only shows it.
                        RadioButton(selected = chosen, onClick = null)
                        IconButton(onClick = { onEdit(p.id) }) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = stringResource(
                                    Res.string.garage_edit_description,
                                    texts.profileName(p.name)
                                )
                            )
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { onEdit(null) }
                    .padding(horizontal = Spacing.card)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(Spacing.card))
                Text(
                    stringResource(Res.string.garage_add_car),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
