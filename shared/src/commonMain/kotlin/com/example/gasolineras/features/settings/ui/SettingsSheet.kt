package com.example.gasolineras.features.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.settings.AppSettings
import com.example.gasolineras.core.settings.ThemeMode
import com.example.gasolineras.core.theme.components.rememberHaptics

private val LABELS = mapOf(
    ThemeMode.SYSTEM to "Sistema",
    ThemeMode.LIGHT to "Claro",
    ThemeMode.DARK to "Oscuro"
)

@Composable
fun SettingsSheet(
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    /** null si el formulario de consentimiento no exige ofrecer esta opcion (o no hay anuncios). */
    onAdsPrivacy: (() -> Unit)? = null
) {
    val haptics = rememberHaptics()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Ajustes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tema", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    ThemeMode.entries.forEachIndexed { i, mode ->
                        ToggleButton(
                            checked = settings.themeMode == mode,
                            onCheckedChange = {
                                haptics.selection()
                                onThemeModeChange(mode)
                            },
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                ThemeMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(LABELS.getValue(mode), maxLines = 1)
                        }
                    }
                }
            }

            SwitchRow(
                title = "Alto contraste",
                description = "Colores con más contraste y barras opacas en lugar de translúcidas.",
                active = settings.highContrast,
                onChange = {
                    haptics.toggle(it)
                    onHighContrastChange(it)
                }
            )

            if (onAdsPrivacy != null) {
                OutlinedButton(onClick = onAdsPrivacy, modifier = Modifier.fillMaxWidth()) {
                    Text("Privacidad de anuncios")
                }
            }

            CreditsSection()
        }
    }
}

/** Atribución de los logos de marca (los de Commons con CC BY-SA 4.0 la exigen). */
@Composable
private fun CreditsSection() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Créditos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            "Logos de marcas: propiedad de sus titulares; se muestran solo para identificar cada " +
                "gasolinera. Plenoil, Ballenoil, Petroprix y Agla: Wikimedia Commons, CC BY-SA 4.0. " +
                "Repsol, Cepsa, Moeve, Galp, Q8, Avia, DISA, Eroski y Tamoil: Wikimedia Commons. " +
                "Shell, Alcampo, Petronor y Plenergy: logo de su web oficial.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Toda la fila es pulsable (objetivo tactil grande) y TalkBack la anuncia como un interruptor. */
@Composable
internal fun SwitchRow(title: String, description: String, active: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = active, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = active, onCheckedChange = null)
    }
}
