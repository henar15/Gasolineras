package com.example.gasolineras.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

/**
 * Grupo de botones conectados de opción única (M3 Expressive "connected button group").
 *
 * Una fila a todo el ancho con botones de igual peso. Los extremos exteriores son píldora; las
 * uniones interiores, esquinas pequeñas que en el seleccionado se redondean del todo (morph con
 * spring expressive en dp, como [ChipCombustible]). El seleccionado lleva relleno de acento y check.
 *
 * Todo va con animate*AsState y depende solo del estado: es interrumpible y con "Quitar
 * animaciones" salta al estado final. La háptica la pone el llamador.
 */
@Composable
internal fun <T> BotonesConectados(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    onSeleccion: (T) -> Unit,
    habilitada: (T) -> Boolean = { true },
    descripcionDeshabilitada: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(SEPARACION),
        verticalAlignment = Alignment.CenterVertically
    ) {
        opciones.forEachIndexed { i, opcion ->
            BotonConectado(
                texto = etiqueta(opcion),
                seleccionado = opcion == seleccionada,
                habilitado = habilitada(opcion),
                primero = i == 0,
                ultimo = i == opciones.lastIndex,
                descripcionDeshabilitada = descripcionDeshabilitada,
                onClick = { onSeleccion(opcion) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BotonConectado(
    texto: String,
    seleccionado: Boolean,
    habilitado: Boolean,
    primero: Boolean,
    ultimo: Boolean,
    descripcionDeshabilitada: String?,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val expressive = remember { MotionScheme.expressive() }
    val esquema = MaterialTheme.colorScheme

    // Forma: spatial expressive, interpolado en dp (en % el radio se recortaría y no se vería el rebote).
    val progreso by animateFloatAsState(
        targetValue = if (seleccionado) 1f else 0f,
        animationSpec = expressive.fastSpatialSpec()
    )
    val interior = lerp(RADIO_INTERIOR, RADIO_EXTERIOR, progreso).coerceAtLeast(0.dp)
    val inicio = if (primero) RADIO_EXTERIOR else interior
    val fin = if (ultimo) RADIO_EXTERIOR else interior
    val forma = RoundedCornerShape(topStart = inicio, bottomStart = inicio, topEnd = fin, bottomEnd = fin)

    // Color y alfa: effects, sin rebote.
    val fondo by animateColorAsState(
        if (seleccionado) esquema.primaryContainer else esquema.surfaceContainerHigh,
        expressive.fastEffectsSpec()
    )
    val contenido by animateColorAsState(
        if (seleccionado) esquema.onPrimaryContainer else esquema.onSurface,
        expressive.fastEffectsSpec()
    )
    val alfa by animateFloatAsState(if (habilitado) 1f else ALFA_DESHABILITADO, expressive.fastEffectsSpec())

    // Como ChipCombustible: área táctil de 48 dp, botón visible de 40; el ripple sigue la forma.
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(ALTO)
            .graphicsLayer { alpha = alfa }
            .clip(forma)
            .background(fondo)
            .selectable(selected = seleccionado, enabled = habilitado, role = Role.RadioButton, onClick = onClick)
            .then(
                if (!habilitado && descripcionDeshabilitada != null) {
                    Modifier.semantics { stateDescription = descripcionDeshabilitada }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contenido) {
            AnimatedVisibility(
                visible = seleccionado,
                enter = fadeIn(expressive.fastEffectsSpec()) +
                    expandHorizontally(expressive.fastSpatialSpec(), expandFrom = Alignment.Start),
                exit = fadeOut(expressive.fastEffectsSpec()) +
                    shrinkHorizontally(expressive.fastSpatialSpec(), shrinkTowards = Alignment.Start)
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp).size(18.dp)
                )
            }
            Text(
                texto,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val ALTO = 40.dp
private val SEPARACION = 2.dp
private val RADIO_EXTERIOR = 20.dp
private val RADIO_INTERIOR = 6.dp
private const val ALFA_DESHABILITADO = 0.38f
