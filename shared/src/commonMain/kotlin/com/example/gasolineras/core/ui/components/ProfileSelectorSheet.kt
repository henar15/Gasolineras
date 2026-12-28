package com.example.gasolineras.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.gasolineras.core.theme.ExpressiveMotion
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.rememberFullSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_add_car
import com.example.gasolineras.resources.garage_edit_description
import com.example.gasolineras.resources.profile_chip_description
import com.example.gasolineras.resources.profile_chip_description_modified
import com.example.gasolineras.resources.profile_summary
import com.example.gasolineras.resources.profile_summary_bifuel
import com.example.gasolineras.resources.profile_switch_car
import com.example.gasolineras.resources.profile_your_cars
import com.example.gasolineras.resources.vehicle_type_car
import com.example.gasolineras.resources.vehicle_type_motorcycle
import com.example.gasolineras.resources.vehicle_type_van
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Icon for each vehicle type (Material Symbols: directions_car, two_wheeler and local_shipping). */
internal fun iconOf(type: VehicleType): ImageVector = when (type) {
    VehicleType.CAR -> AppIcons.DirectionsCar
    VehicleType.MOTORCYCLE -> AppIcons.Motorcycle
    VehicleType.VAN -> AppIcons.Van
}

@Composable
internal fun labelOf(type: VehicleType): String = stringResource(
    when (type) {
        VehicleType.CAR -> Res.string.vehicle_type_car
        VehicleType.MOTORCYCLE -> Res.string.vehicle_type_motorcycle
        VehicleType.VAN -> Res.string.vehicle_type_van
    }
)

/**
 * "Gasóleo A · 50 L · 6,0 L/100", with " · GLP" if it is bifuel. The fuel is the search one: the one that is applied.
 */
@Composable
internal fun profileSummary(profile: VehicleProfile): String {
    val texts = LocalFormatTexts.current
    val v = profile.vehicle
    val base = stringResource(
        Res.string.profile_summary,
        texts.fuelLabel(profile.search.fuel),
        v.tankLiters,
        formatDecimal(v.consumptionL100, 1)
    )
    return if (v.bifuelLpg) stringResource(Res.string.profile_summary_bifuel, base) else base
}

/**
 * Active profile chip inside the search row. 32 dp tall: it fits in the row (56 dp of the field) without changing its
 * height. The name slides when the profile changes and a dot warns of unsaved changes.
 */
@Composable
internal fun ProfileChip(profile: VehicleProfile, modified: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val texts = LocalFormatTexts.current
    val expressive = ExpressiveMotion
    val scheme = MaterialTheme.colorScheme
    val description = stringResource(
        if (modified) Res.string.profile_chip_description_modified else Res.string.profile_chip_description,
        texts.profileName(profile.name)
    )
    val switchLabel = stringResource(Res.string.profile_switch_car)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(scheme.secondaryContainer)
            .clickable(onClickLabel = switchLabel, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }
            .padding(start = Spacing.item, end = Spacing.group)
    ) {
        AnimatedContent(
            targetState = profile.type,
            transitionSpec = {
                (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.92f)) togetherWith
                    fadeOut(expressive.fastEffectsSpec())
            }
        ) { type ->
            Icon(iconOf(type), contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(Spacing.item))
        ProfileName(texts.profileName(profile.name), expressive)
        // The family of the profile's fuel: it morphs when the new profile uses another family.
        FuelFamilyShape(profile.search.fuel.family, 14.dp, Modifier.padding(start = Spacing.item))
        AnimatedVisibility(
            visible = modified,
            enter = scaleIn(expressive.fastSpatialSpec(), initialScale = 0.6f) + fadeIn(expressive.fastEffectsSpec()),
            exit = scaleOut(expressive.fastEffectsSpec(), targetScale = 0.6f) + fadeOut(expressive.fastEffectsSpec())
        ) {
            Row {
                Spacer(Modifier.width(Spacing.item))
                Box(Modifier.size(6.dp).clip(CircleShape).background(scheme.primary))
            }
        }
    }
}

/** The profile name; a new one slides in from below. */
@Composable
private fun ProfileName(name: String, expressive: MotionScheme) {
    AnimatedContent(
        targetState = name,
        transitionSpec = {
            (slideInVertically(expressive.fastSpatialSpec()) { it / 2 } + fadeIn(expressive.fastEffectsSpec())) togetherWith
                (slideOutVertically(expressive.fastSpatialSpec()) { -it / 2 } + fadeOut(expressive.fastEffectsSpec()))
        }
    ) { shown ->
        Text(
            shown,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 96.dp)
        )
    }
}

/** List of profiles to change the active one, edit one or add another. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSelectorSheet(
    profiles: Profiles,
    onPick: (String) -> Unit,
    onEdit: (String) -> Unit,
    onAdd: () -> Unit,
    onClose: () -> Unit
) {
    val haptics = rememberHaptics()
    val sheetState = rememberFullSheetState()
    val scope = rememberCoroutineScope()
    val texts = LocalFormatTexts.current
    var closing by remember { mutableStateOf(false) }
    // Closes with the sheet animation and then notifies (otherwise it would disappear abruptly).
    fun closeAnd(action: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion { cause ->
            closing = false
            onClose()
            if (cause == null) action()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.section)
        ) {
            Text(
                stringResource(Res.string.profile_your_cars),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.item)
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
                                    haptics.selection()
                                    closeAnd { onPick(p.id) }
                                }
                            )
                            .padding(start = Spacing.screen, end = Spacing.item)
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
                        IconButton(onClick = { closeAnd { onEdit(p.id) } }) {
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
                    .clickable(role = Role.Button) { closeAnd(onAdd) }
                    .padding(horizontal = Spacing.screen)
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
