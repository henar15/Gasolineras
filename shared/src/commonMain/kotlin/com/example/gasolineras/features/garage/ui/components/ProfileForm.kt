package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.RADII_KM
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.ConnectedButtons
import com.example.gasolineras.core.ui.components.FuelChip
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.labelOf
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.editor_delete_button
import com.example.gasolineras.resources.editor_delete_only_note
import com.example.gasolineras.resources.editor_name_count
import com.example.gasolineras.resources.editor_name_label
import com.example.gasolineras.resources.editor_name_placeholder
import com.example.gasolineras.resources.editor_name_required
import com.example.gasolineras.resources.editor_order_title
import com.example.gasolineras.resources.editor_radius_all
import com.example.gasolineras.resources.editor_radius_km
import com.example.gasolineras.resources.editor_radius_title
import com.example.gasolineras.resources.editor_search_title
import com.example.gasolineras.resources.editor_type_title
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.stringResource

/** The car name with its length counter; it is an error while blank. */
@Composable
fun ProfileNameField(name: String, valid: Boolean, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val nameLabel = stringResource(Res.string.editor_name_label)
    OutlinedTextField(
        value = name,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = nameLabel },
        label = { Text(nameLabel) },
        placeholder = { Text(stringResource(Res.string.editor_name_placeholder)) },
        singleLine = true,
        isError = !valid,
        supportingText = {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    text = if (valid) "" else stringResource(Res.string.editor_name_required),
                    modifier = Modifier.weight(1f)
                )
                Text(stringResource(Res.string.editor_name_count, name.length, MAX_PROFILE_NAME_LENGTH))
            }
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    )
}

/** A labelled group of controls. */
@Composable
fun FormSection(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}

@Composable
fun VehicleTypeSection(selected: VehicleType, onSelect: (VehicleType) -> Unit, modifier: Modifier = Modifier) {
    FormSection(stringResource(Res.string.editor_type_title), modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.item), modifier = Modifier.selectableGroup()) {
            VehicleType.entries.forEach { type ->
                FuelChip(
                    text = labelOf(type),
                    selectedItem = selected == type,
                    overMap = false,
                    followWhenMarked = false,
                    onClick = { onSelect(type) }
                )
            }
        }
    }
}

/** What Explore starts with: the order and the maximum distance. */
@Composable
fun SearchDefaultsSection(
    search: SearchPreferences,
    onSortOrder: (SortOrder) -> Unit,
    onRadius: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val texts = LocalFormatTexts.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        Text(stringResource(Res.string.editor_search_title), style = MaterialTheme.typography.titleSmall)
        FormSection(stringResource(Res.string.editor_order_title)) {
            ConnectedButtons(
                options = SortOrder.entries,
                selected = search.sortOrder,
                label = { texts.sortLabel(it) },
                onSelection = onSortOrder
            )
        }
        FormSection(stringResource(Res.string.editor_radius_title)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.item), modifier = Modifier.selectableGroup()) {
                RADII_KM.forEach { radius ->
                    FuelChip(
                        text = radius?.let { stringResource(Res.string.editor_radius_km, it) }
                            ?: stringResource(Res.string.editor_radius_all),
                        selectedItem = search.radiusKm == radius,
                        overMap = false,
                        followWhenMarked = false,
                        onClick = { onRadius(radius) }
                    )
                }
            }
        }
    }
}

/** The delete button; when it is the only car it is disabled and says why. */
@Composable
fun DeleteProfileSection(canDelete: Boolean, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.tight)) {
        HorizontalDivider()
        TextButton(
            enabled = canDelete,
            onClick = onDelete,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) { Text(stringResource(Res.string.editor_delete_button)) }
        if (!canDelete) {
            Text(
                text = stringResource(Res.string.editor_delete_only_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.group)
            )
        }
    }
}
