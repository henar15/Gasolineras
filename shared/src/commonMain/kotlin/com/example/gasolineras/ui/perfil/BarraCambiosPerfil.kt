package com.example.gasolineras.ui.perfil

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
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.domain.model.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.domain.model.VehicleProfile
import com.example.gasolineras.domain.model.VehicleType
import com.example.gasolineras.ui.componentes.FuelChip
import com.example.gasolineras.ui.componentes.rememberHaptics
import com.example.gasolineras.ui.theme.floatingGlass

/**
 * Píldora "Cambios sin guardar" bajo los chips de combustible cuando la búsqueda se aparta del perfil
 * activo. Restaurar vuelve al perfil; Guardar abre un menú (actualizar el actual, otro o crear uno).
 * Al guardar deja de estar modificado y la barra sale sola.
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
    val expressive = remember { MotionScheme.expressive() }
    val haptics = rememberHaptics()
    var menuOpen by remember { mutableStateOf(false) }
    var otherDialog by rememberSaveable { mutableStateOf(false) }
    var newDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier) {
    // Entra y sale por arriba (de debajo de los chips): spatial expressive al entrar, effects rápidos al salir.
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
                    "Cambios sin guardar",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        // Lo lee el aviso de abajo: aquí se repetiría.
                        .clearAndSetSemantics {}
                )
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = {
                    haptics.toggle(false)
                    onRestore()
                }) { Text("Restaurar", maxLines = 1) }
                Box {
                    FilledTonalButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.semantics { onClick(label = "Elegir cómo guardar", action = null) }
                    ) { Text("Guardar", maxLines = 1) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Actualizar «${active.name}»") },
                            onClick = {
                                menuOpen = false
                                haptics.confirm()
                                onRefresh(active.id)
                            }
                        )
                        if (others.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Actualizar otro perfil…") },
                                onClick = {
                                    menuOpen = false
                                    otherDialog = true
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Guardar como perfil nuevo…") },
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
    // Aviso para TalkBack: un nodo que siempre está compuesto (y con tamaño, o el árbol de accesibilidad
    // lo descarta) y cuyo texto cambia al aparecer la barra. Una liveRegion dentro del AnimatedVisibility
    // nace con la barra y no se anuncia.
    Box(
        Modifier
            .size(1.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = if (visible) "Cambios sin guardar" else ""
            }
    )
    }

    if (otherDialog) {
        AlertDialog(
            onDismissRequest = { otherDialog = false },
            title = { Text("Actualizar otro perfil") },
            text = {
                Column {
                    Text(
                        "Guarda esta búsqueda en otro perfil y pasa a usarlo.",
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
                                    // Un segundo toque mientras el diálogo se cierra no guarda dos veces.
                                    if (!otherDialog) return@clickable
                                    otherDialog = false
                                    haptics.confirm()
                                    onRefresh(p.id)
                                }
                                .padding(horizontal = 4.dp)
                        ) {
                            Icon(iconOf(p.type), contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(p.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { otherDialog = false }) { Text("Cancelar") } }
        )
    }

    if (newDialog) {
        NewProfileDialog(
            initialType = active.type,
            onSave = { name, type ->
                // Un segundo toque mientras el diálogo se cierra no crea otro perfil.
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
        title = { Text("Perfil nuevo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_PROFILE_NAME_LENGTH) },
                    label = { Text("Nombre") },
                    supportingText = { Text("${name.length}/$MAX_PROFILE_NAME_LENGTH") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                // Como en el editor: elección única (RadioButton dentro de un grupo para TalkBack).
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
            TextButton(enabled = valid, onClick = { onSave(name.trim(), type) }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar") } }
    )
}
