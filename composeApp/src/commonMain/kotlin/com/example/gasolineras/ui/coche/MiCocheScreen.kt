package com.example.gasolineras.ui.coche

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.RadioButton
import androidx.compose.ui.unit.dp
import com.example.gasolineras.domain.model.Repostaje
import com.example.gasolineras.domain.model.Perfiles
import com.example.gasolineras.domain.util.autonomiaEstimadaKm
import com.example.gasolineras.domain.util.consumoReal
import com.example.gasolineras.domain.util.costePor100Km
import com.example.gasolineras.domain.util.gastoPorMes
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.componentes.PantallaHerramienta
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.perfil.iconoDe
import com.example.gasolineras.ui.perfil.resumenPerfil
import com.example.gasolineras.ui.theme.Iconos

private val NOMBRES_MES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

@Composable
fun MiCocheScreen(
    perfiles: Perfiles,
    repostajes: List<Repostaje>,
    onActivar: (String) -> Unit,
    /** null = coche nuevo. */
    onEditar: (String?) -> Unit,
    onVerRepostajes: () -> Unit,
    onVerGlp: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val perfil = perfiles.activo
    val vehiculo = perfil.vehiculo
    val autonomia = remember(vehiculo.litrosDeposito, vehiculo.consumoL100) {
        autonomiaEstimadaKm(vehiculo.litrosDeposito, vehiculo.consumoL100)
    }

    val meses = remember(repostajes) { gastoPorMes(repostajes) }
    val ultimoMes = meses.firstOrNull()
    val combustibleEfectivo = remember(repostajes, vehiculo, perfil.busqueda.combustible) {
        if (vehiculo.bifuelGlp) vehiculo.combustibleBase else repostajes.firstOrNull()?.combustible ?: perfil.busqueda.combustible
    }
    val consumo = remember(repostajes, combustibleEfectivo) {
        consumoReal(repostajes, combustibleEfectivo)
    }
    val coste = remember(repostajes) { costePor100Km(repostajes) }

    if (onBack != null) {
        PantallaHerramienta(titulo = "Mi Coche", onBack = onBack) { padding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CuerpoMiCoche(
                    perfiles = perfiles,
                    autonomia = autonomia,
                    repostajes = repostajes,
                    ultimoMes = ultimoMes,
                    consumo = consumo,
                    coste = coste,
                    onActivar = onActivar,
                    onEditar = onEditar,
                    onVerRepostajes = onVerRepostajes,
                    onVerGlp = onVerGlp
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Mi Coche",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            CuerpoMiCoche(
                perfiles = perfiles,
                autonomia = autonomia,
                repostajes = repostajes,
                ultimoMes = ultimoMes,
                consumo = consumo,
                coste = coste,
                onActivar = onActivar,
                onEditar = onEditar,
                onVerRepostajes = onVerRepostajes,
                onVerGlp = onVerGlp
            )
        }
    }
}

@Composable
private fun CuerpoMiCoche(
    perfiles: Perfiles,
    autonomia: Int,
    repostajes: List<Repostaje>,
    ultimoMes: com.example.gasolineras.domain.util.GastoMes?,
    consumo: com.example.gasolineras.domain.util.ConsumoReal?,
    coste: Double?,
    onActivar: (String) -> Unit,
    onEditar: (String?) -> Unit,
    onVerRepostajes: () -> Unit,
    onVerGlp: () -> Unit
) {
        val perfil = perfiles.activo
        val vehiculo = perfil.vehiculo
        // Tarjeta Héroe del Vehículo
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(iconoDe(perfil.tipo), contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = perfil.nombre,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (vehiculo.bifuelGlp) {
                                "${vehiculo.combustibleBase.etiqueta} + GLP (Bifuel)"
                            } else {
                                perfil.busqueda.combustible.etiqueta
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${vehiculo.litrosDeposito} L depósito · ${formatearDecimal(vehiculo.consumoL100, 1)} L/100 km",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(onClick = { onEditar(perfil.id) }) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Editar ${perfil.nombre}",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Autonomía estimada",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "~$autonomia km",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Teórica con depósito lleno según tu consumo configurado",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        MisCoches(perfiles = perfiles, onActivar = onActivar, onEditar = onEditar)

        // Tarjeta Interactiva: Mis Repostajes
        Card(
            onClick = onVerRepostajes,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Iconos.Surtidor, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Mis Repostajes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (repostajes.isEmpty()) {
                    Text(
                        text = "Apunta tus repostajes con los km para calcular tu consumo real L/100 y coste/km.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = onVerRepostajes,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Text("Registrar primer repostaje")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (ultimoMes != null) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Gasto ${NOMBRES_MES.getOrElse(ultimoMes.mes - 1) { "" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${formatearDecimal(ultimoMes.importe, 2)} €",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${formatearDecimal(ultimoMes.litros, 1)} L repostados",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Consumo real",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (consumo != null) {
                                Text(
                                    text = "${formatearDecimal(consumo.l100, 1)} L/100",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "en ${consumo.km} km",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Faltan datos",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Faltan dos llenados con km",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (coste != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Coste medio acumulado: ${formatearDecimal(coste, 2)} \u20ac / 100 km",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tarjeta Interactiva: ¿Me conviene el GLP?
        Card(
            onClick = onVerGlp,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("💡", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "¿Me conviene el GLP?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = if (vehiculo.bifuelGlp) {
                        "Tu vehículo ya es Bifuel. Comprueba cuánto ahorras respecto a circular solo con gasolina o diésel."
                    } else {
                        "Calcula si te compensa adaptar tu vehículo a GLP según tus kilómetros anuales y consumo."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

/** Todos los perfiles: tocar uno lo activa, el lapiz lo edita y al final se anade otro. */
@Composable
private fun MisCoches(perfiles: Perfiles, onActivar: (String) -> Unit, onEditar: (String?) -> Unit) {
    val haptica = rememberHaptica()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                text = "Mis coches",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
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
                                    if (!elegido) {
                                        haptica.seleccion()
                                        onActivar(p.id)
                                    }
                                }
                            )
                            .padding(start = 16.dp, end = 4.dp)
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
                        IconButton(onClick = { onEditar(p.id) }) {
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
                    .clickable(role = Role.Button) { onEditar(null) }
                    .padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Text("A\u00f1adir coche", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
