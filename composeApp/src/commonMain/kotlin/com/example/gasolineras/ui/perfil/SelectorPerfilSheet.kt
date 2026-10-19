package com.example.gasolineras.ui.perfil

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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.Perfiles
import com.example.gasolineras.domain.model.TipoVehiculo
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.theme.Iconos
import kotlinx.coroutines.launch

/** Icono de cada tipo de vehículo (Material Symbols: directions_car, two_wheeler y local_shipping). */
internal fun iconoDe(tipo: TipoVehiculo): ImageVector = when (tipo) {
    TipoVehiculo.COCHE -> Iconos.DirectionsCar
    TipoVehiculo.MOTO -> Iconos.Moto
    TipoVehiculo.FURGONETA -> Iconos.Furgoneta
}

internal fun etiquetaDe(tipo: TipoVehiculo): String = when (tipo) {
    TipoVehiculo.COCHE -> "Coche"
    TipoVehiculo.MOTO -> "Moto"
    TipoVehiculo.FURGONETA -> "Furgoneta"
}

/** "Gasóleo A · 50 L · 6,0 L/100", con " · GLP" si es bifuel. El combustible es el de búsqueda: el que se aplica. */
internal fun resumenPerfil(perfil: PerfilCoche): String {
    val v = perfil.vehiculo
    val base = "${perfil.busqueda.combustible.etiqueta} · ${v.litrosDeposito} L · ${formatearDecimal(v.consumoL100, 1)} L/100"
    return if (v.bifuelGlp) "$base · GLP" else base
}

/**
 * Chip del perfil activo dentro de la fila del buscador. 32 dp de alto: cabe en la fila (56 dp del
 * campo) sin cambiar su altura. El nombre se desliza al cambiar de perfil y un punto avisa de cambios
 * sin guardar.
 */
@Composable
internal fun ChipPerfil(perfil: PerfilCoche, modificado: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val expressive = remember { MotionScheme.expressive() }
    val esquema = MaterialTheme.colorScheme
    val descripcion = "Perfil: ${perfil.nombre}${if (modificado) ", con cambios sin guardar" else ""}"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .clip(CircleShape)
            .background(esquema.secondaryContainer)
            .clickable(onClickLabel = "Cambiar de coche", onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = descripcion
                role = Role.Button
            }
            .padding(start = 8.dp, end = 10.dp)
    ) {
        AnimatedContent(
            targetState = perfil.tipo,
            transitionSpec = {
                (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.92f)) togetherWith
                    fadeOut(expressive.fastEffectsSpec())
            }
        ) { tipo ->
            Icon(iconoDe(tipo), contentDescription = null, tint = esquema.onSecondaryContainer, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(6.dp))
        AnimatedContent(
            targetState = perfil.nombre,
            transitionSpec = {
                (slideInVertically(expressive.fastSpatialSpec()) { it / 2 } + fadeIn(expressive.fastEffectsSpec())) togetherWith
                    (slideOutVertically(expressive.fastSpatialSpec()) { -it / 2 } + fadeOut(expressive.fastEffectsSpec()))
            }
        ) { nombre ->
            Text(
                nombre,
                style = MaterialTheme.typography.labelLarge,
                color = esquema.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 96.dp)
            )
        }
        AnimatedVisibility(
            visible = modificado,
            enter = scaleIn(expressive.fastSpatialSpec(), initialScale = 0.6f) + fadeIn(expressive.fastEffectsSpec()),
            exit = scaleOut(expressive.fastEffectsSpec(), targetScale = 0.6f) + fadeOut(expressive.fastEffectsSpec())
        ) {
            Row {
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(6.dp).clip(CircleShape).background(esquema.primary))
            }
        }
    }
}

/** Lista de perfiles para cambiar el activo, editar uno o añadir otro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorPerfilSheet(
    perfiles: Perfiles,
    onElegir: (String) -> Unit,
    onEditar: (String) -> Unit,
    onAnadir: () -> Unit,
    onCerrar: () -> Unit
) {
    val haptica = rememberHaptica()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Cierra con la animación del sheet y después avisa (si no, desaparecería de golpe).
    fun cerrarY(accion: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onCerrar()
            accion()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Text(
                "Tus coches",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Column(Modifier.selectableGroup()) {
                perfiles.lista.forEach { p ->
                    val elegido = p.id == perfiles.activoId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .selectable(
                                selected = elegido,
                                role = Role.RadioButton,
                                onClick = {
                                    haptica.seleccion()
                                    cerrarY { onElegir(p.id) }
                                }
                            )
                            .padding(start = 24.dp, end = 8.dp)
                    ) {
                        Icon(iconoDe(p.tipo), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(p.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                resumenPerfil(p),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // La fila entera es el control; el radio solo lo muestra.
                        RadioButton(selected = elegido, onClick = null)
                        IconButton(onClick = { cerrarY { onEditar(p.id) } }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar ${p.nombre}")
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { cerrarY(onAnadir) }
                    .padding(horizontal = 24.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Text("Añadir coche", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
