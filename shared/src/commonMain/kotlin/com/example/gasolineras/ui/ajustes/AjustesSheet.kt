package com.example.gasolineras.ui.ajustes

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
import com.example.gasolineras.data.local.Ajustes
import com.example.gasolineras.data.local.ModoTema
import com.example.gasolineras.ui.componentes.rememberHaptica

private val ETIQUETAS = mapOf(
    ModoTema.SISTEMA to "Sistema",
    ModoTema.CLARO to "Claro",
    ModoTema.OSCURO to "Oscuro"
)

@Composable
fun AjustesSheet(
    ajustes: Ajustes,
    onModoTemaChange: (ModoTema) -> Unit,
    onAltoContrasteChange: (Boolean) -> Unit,
    onCerrar: () -> Unit,
    /** null si el formulario de consentimiento no exige ofrecer esta opcion (o no hay anuncios). */
    onPrivacidadAnuncios: (() -> Unit)? = null
) {
    val haptica = rememberHaptica()
    ModalBottomSheet(
        onDismissRequest = onCerrar,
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
                    ModoTema.entries.forEachIndexed { i, modo ->
                        ToggleButton(
                            checked = ajustes.modoTema == modo,
                            onCheckedChange = {
                                haptica.seleccion()
                                onModoTemaChange(modo)
                            },
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                ModoTema.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(ETIQUETAS.getValue(modo), maxLines = 1)
                        }
                    }
                }
            }

            FilaInterruptor(
                titulo = "Alto contraste",
                descripcion = "Colores con más contraste y barras opacas en lugar de translúcidas.",
                activo = ajustes.altoContraste,
                onChange = {
                    haptica.alternar(it)
                    onAltoContrasteChange(it)
                }
            )

            if (onPrivacidadAnuncios != null) {
                OutlinedButton(onClick = onPrivacidadAnuncios, modifier = Modifier.fillMaxWidth()) {
                    Text("Privacidad de anuncios")
                }
            }

            SeccionCreditos()
        }
    }
}

/** Atribución de los logos de marca (los de Commons con CC BY-SA 4.0 la exigen). */
@Composable
private fun SeccionCreditos() {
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
internal fun FilaInterruptor(titulo: String, descripcion: String, activo: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = activo, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = activo, onCheckedChange = null)
    }
}
