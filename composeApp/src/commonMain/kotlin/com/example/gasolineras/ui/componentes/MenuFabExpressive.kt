package com.example.gasolineras.ui.componentes

import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.example.gasolineras.ui.theme.Iconos

private data class AccionMenu(val etiqueta: String, val icono: ImageVector, val onClick: () -> Unit)

/**
 * FAB de herramientas (M3 Expressive). La forma, el icono + → ×, el stagger y la semántica los pone
 * el componente. El atrás del sistema lo gestiona la pantalla (ManejarAtras en cascada).
 * Las acciones NO cierran el menú: lo hace quien las pasa, para distinguir "elegir" de "cancelar".
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MenuFabExpressive(
    expandido: Boolean,
    onExpandidoChange: (Boolean) -> Unit,
    onMiCoche: () -> Unit,
    onEnRuta: () -> Unit,
    onFavoritas: () -> Unit,
    onGlp: () -> Unit,
    onAjustes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptica = rememberHaptica()
    // De arriba abajo; lo más usado queda más cerca del FAB.
    val acciones = listOf(
        AccionMenu("Ajustes", Icons.Filled.Settings, onAjustes),
        AccionMenu("¿Me conviene el GLP?", Iconos.Surtidor, onGlp),
        AccionMenu("Mi coche", Iconos.DirectionsCar, onMiCoche),
        AccionMenu("En mi ruta", Iconos.Directions, onEnRuta),
        AccionMenu("Favoritas y alertas", Icons.Filled.Favorite, onFavoritas)
    )
    FloatingActionButtonMenu(
        expanded = expandido,
        modifier = modifier,
        button = {
            ToggleFloatingActionButton(
                checked = expandido,
                onCheckedChange = {
                    haptica.alternar(it)
                    onExpandidoChange(it)
                },
                modifier = Modifier.semantics {
                    contentDescription = "Herramientas"
                    stateDescription = if (expandido) "Abierto" else "Cerrado"
                }
            ) {
                val icono by remember {
                    derivedStateOf { if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.Add }
                }
                Icon(
                    painter = rememberVectorPainter(icono),
                    contentDescription = null,
                    modifier = Modifier.animateIcon({ checkedProgress })
                )
            }
        }
    ) {
        acciones.forEach { accion ->
            FloatingActionButtonMenuItem(
                onClick = accion.onClick,
                // Icono al final: con los ítems alineados a la derecha, los iconos quedan en columna.
                // El componente siempre pinta `icon` antes del texto, así que va dentro de `text`.
                icon = {},
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(accion.etiqueta)
                        Icon(accion.icono, contentDescription = null)
                    }
                }
            )
        }
    }
}

/** Atenúa el mapa y el sheet con el menú abierto; tocar fuera lo cierra. */
@Composable
fun ScrimMenu(visible: Boolean, onCerrar: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    val haptica = rememberHaptica()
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
                    haptica.alternar(false)
                    onCerrar()
                }
                .semantics { contentDescription = "Cerrar herramientas" }
        )
    }
}
