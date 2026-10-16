package com.example.gasolineras.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.platform.ManejarAtras
import com.example.gasolineras.ui.theme.Iconos

@Composable
fun MenuFabExpressive(
    expandido: Boolean,
    onExpandidoChange: (Boolean) -> Unit,
    onMiCoche: () -> Unit,
    onEnRuta: () -> Unit,
    onFavoritas: () -> Unit,
    onAjustes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptica = rememberHaptica()
    val motion = MaterialTheme.motionScheme
    ManejarAtras(activo = expandido) {
        onExpandidoChange(false)
    }

    val rotacion by animateFloatAsState(
        targetValue = if (expandido) 135f else 0f,
        animationSpec = motion.fastSpatialSpec()
    )

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = expandido,
            enter = fadeIn(animationSpec = motion.fastEffectsSpec()),
            exit = fadeOut(animationSpec = motion.fastEffectsSpec())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptica.alternar(false)
                            onExpandidoChange(false)
                        }
                    )
            )
        }

        // Columna vertical con las 4 acciones y el FAB principal anclado abajo a la derecha
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Item 1: Mi Coche (el más alejado del FAB)
            ElementoMenuFab(
                visible = expandido,
                delayMillis = 75,
                etiqueta = "Mi Coche",
                icono = Iconos.DirectionsCar,
                onClick = {
                    onExpandidoChange(false)
                    onMiCoche()
                }
            )

            // Item 2: En mi ruta
            ElementoMenuFab(
                visible = expandido,
                delayMillis = 50,
                etiqueta = "En mi ruta",
                icono = Iconos.Directions,
                onClick = {
                    onExpandidoChange(false)
                    onEnRuta()
                }
            )

            // Item 3: Favoritas y alertas
            ElementoMenuFab(
                visible = expandido,
                delayMillis = 25,
                etiqueta = "Favoritas y alertas",
                icono = Icons.Filled.Favorite,
                onClick = {
                    onExpandidoChange(false)
                    onFavoritas()
                }
            )

            // Item 4: Ajustes (el más cercano al FAB)
            ElementoMenuFab(
                visible = expandido,
                delayMillis = 0,
                etiqueta = "Ajustes",
                icono = Icons.Filled.Settings,
                onClick = {
                    onExpandidoChange(false)
                    onAjustes()
                }
            )
            // FAB Principal expandible
            FloatingActionButton(
                onClick = {
                    val nuevo = !expandido
                    haptica.alternar(nuevo)
                    onExpandidoChange(nuevo)
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = if (expandido) "Cerrar herramientas" else "Abrir herramientas",
                    modifier = Modifier.rotate(rotacion)
                )
            }
        }
    }
}

@Composable
private fun ElementoMenuFab(
    visible: Boolean,
    delayMillis: Int,
    etiqueta: String,
    icono: ImageVector,
    onClick: () -> Unit
) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.92f, animationSpec = tween(durationMillis = 200, delayMillis = delayMillis)) +
            fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = delayMillis)),
        exit = scaleOut(targetScale = 0.92f, animationSpec = motion.fastSpatialSpec()) +
            fadeOut(animationSpec = motion.fastEffectsSpec())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 3.dp
            ) {
                Text(
                    text = etiqueta,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            SmallFloatingActionButton(
                onClick = onClick,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
            ) {
                Icon(icono, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }
}
