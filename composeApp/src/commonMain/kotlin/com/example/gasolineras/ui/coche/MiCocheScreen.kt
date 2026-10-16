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
import androidx.compose.ui.unit.dp
import com.example.gasolineras.domain.model.Repostaje
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.util.autonomiaEstimadaKm
import com.example.gasolineras.domain.util.consumoReal
import com.example.gasolineras.domain.util.costePor100Km
import com.example.gasolineras.domain.util.gastoPorMes
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.componentes.PantallaHerramienta
import com.example.gasolineras.ui.theme.Iconos

private val NOMBRES_MES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

@Composable
fun MiCocheScreen(
    vehiculo: Vehiculo,
    repostajes: List<Repostaje>,
    onEditarCoche: () -> Unit,
    onVerRepostajes: () -> Unit,
    onVerGlp: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val autonomia = remember(vehiculo.litrosDeposito, vehiculo.consumoL100) {
        autonomiaEstimadaKm(vehiculo.litrosDeposito, vehiculo.consumoL100)
    }

    val meses = remember(repostajes) { gastoPorMes(repostajes) }
    val ultimoMes = meses.firstOrNull()
    val combustibleEfectivo = remember(repostajes, vehiculo) {
        if (vehiculo.bifuelGlp) vehiculo.combustibleBase else repostajes.firstOrNull()?.combustible ?: vehiculo.combustibleBase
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
                    vehiculo = vehiculo,
                    autonomia = autonomia,
                    repostajes = repostajes,
                    ultimoMes = ultimoMes,
                    consumo = consumo,
                    coste = coste,
                    onEditarCoche = onEditarCoche,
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
                vehiculo = vehiculo,
                autonomia = autonomia,
                repostajes = repostajes,
                ultimoMes = ultimoMes,
                consumo = consumo,
                coste = coste,
                onEditarCoche = onEditarCoche,
                onVerRepostajes = onVerRepostajes,
                onVerGlp = onVerGlp
            )
        }
    }
}

@Composable
private fun CuerpoMiCoche(
    vehiculo: Vehiculo,
    autonomia: Int,
    repostajes: List<Repostaje>,
    ultimoMes: com.example.gasolineras.domain.util.GastoMes?,
    consumo: com.example.gasolineras.domain.util.ConsumoReal?,
    coste: Double?,
    onEditarCoche: () -> Unit,
    onVerRepostajes: () -> Unit,
    onVerGlp: () -> Unit
) {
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
                            Icon(Iconos.DirectionsCar, contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (vehiculo.bifuelGlp) {
                                "${vehiculo.combustibleBase.etiqueta} + GLP (Bifuel)"
                            } else {
                                vehiculo.combustibleBase.etiqueta
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${vehiculo.litrosDeposito} L depósito · ${formatearDecimal(vehiculo.consumoL100, 1)} L/100 km",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(onClick = onEditarCoche) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Editar coche",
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
