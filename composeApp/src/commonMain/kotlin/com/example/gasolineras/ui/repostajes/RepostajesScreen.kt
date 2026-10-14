package com.example.gasolineras.ui.repostajes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.data.local.RepostajesRepositorio
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Repostaje
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.util.consumoReal
import com.example.gasolineras.domain.util.costePor100Km
import com.example.gasolineras.domain.util.gastoPorMes
import com.example.gasolineras.ui.componentes.PantallaHerramienta
import com.example.gasolineras.ui.componentes.aDecimal
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.format.formatearDecimal
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private val MESES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

@Composable
fun RepostajesScreen(
    repositorio: RepostajesRepositorio,
    vehiculo: Vehiculo,
    onBack: () -> Unit
) {
    val repostajes by repositorio.items.collectAsStateWithLifecycle()
    var anadiendo by rememberSaveable { mutableStateOf(false) }
    val haptica = rememberHaptica()

    PantallaHerramienta(
        titulo = "Mis repostajes",
        onBack = onBack,
        flotante = {
            ExtendedFloatingActionButton(
                onClick = { anadiendo = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Añadir") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Resumen(repostajes) }
            if (repostajes.isEmpty()) {
                item {
                    Text(
                        "Apunta cada repostaje con los km del cuentakilómetros y la app calculará tu consumo " +
                            "real (entre dos llenados completos) y lo que gastas al mes. En un bifuel, la " +
                            "comparativa con GLP usará esos consumos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(repostajes, key = { it.id }) { r ->
                FilaRepostaje(
                    r,
                    onBorrar = {
                        haptica.confirmar()
                        repositorio.borrar(r.id)
                    }
                )
            }
        }
    }

    if (anadiendo) {
        val opciones = if (vehiculo.bifuelGlp) {
            listOf(Combustible.GLP, vehiculo.combustibleBase)
        } else {
            Combustible.entries.filter { it.principal }
        }
        DialogoRepostaje(
            opciones = opciones,
            ultimo = repostajes.firstOrNull(),
            onGuardar = {
                haptica.confirmar()
                repositorio.anadir(it)
                anadiendo = false
            },
            onCerrar = { anadiendo = false }
        )
    }
}

@Composable
private fun Resumen(repostajes: List<Repostaje>) {
    val combustibles = remember(repostajes) { repostajes.map { it.combustible }.distinct() }
    val meses = remember(repostajes) { gastoPorMes(repostajes) }
    val coste = remember(repostajes) { costePor100Km(repostajes) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            combustibles.forEach { c ->
                val real = consumoReal(repostajes, c)
                Dato(
                    titulo = "Consumo ${c.etiqueta}",
                    valor = real?.let { "${formatearDecimal(it.l100, 1)} L/100" } ?: "—",
                    detalle = real?.let { "en ${it.km} km" } ?: "Faltan dos llenados con km"
                )
            }
            coste?.let { Dato("Coste", "${formatearDecimal(it, 2)} €/100", "todo lo repostado") }
            meses.firstOrNull()?.let { m ->
                Dato("Gasto en ${MESES[m.mes - 1]}", "${formatearDecimal(m.importe, 2)} €", "${formatearDecimal(m.litros, 1)} L")
            }
        }
        if (meses.size > 1) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Por meses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    meses.take(6).forEach { m ->
                        Row {
                            Text("${MESES[m.mes - 1].replaceFirstChar { it.uppercase() }} ${m.anio}", Modifier.weight(1f))
                            Text("${formatearDecimal(m.importe, 2)} €", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Dato(titulo: String, valor: String, detalle: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.width(156.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, maxLines = 2)
            Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(detalle, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun FilaRepostaje(r: Repostaje, onBorrar: () -> Unit) {
    val fecha = remember(r.fechaMs) {
        Instant.fromEpochMilliseconds(r.fechaMs).toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${formatearDecimal(r.importe, 2)} € · ${formatearDecimal(r.litros, 2)} L de ${r.combustible.etiqueta}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    listOfNotNull(
                        "${fecha.day}/${fecha.month.number}/${fecha.year}",
                        "${formatearDecimal(r.precioLitro, 3)} €/L",
                        r.kmCuentakilometros?.let { "$it km" },
                        if (r.lleno) "lleno" else "parcial"
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onBorrar) { Icon(Icons.Filled.Delete, contentDescription = "Borrar repostaje") }
        }
    }
}

@Composable
private fun DialogoRepostaje(
    opciones: List<Combustible>,
    ultimo: Repostaje?,
    onGuardar: (Repostaje) -> Unit,
    onCerrar: () -> Unit
) {
    var combustible by remember { mutableStateOf(ultimo?.combustible?.takeIf { it in opciones } ?: opciones.first()) }
    var litros by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var lleno by remember { mutableStateOf(true) }
    val l = litros.aDecimal()?.takeIf { it > 0 }
    val p = precio.aDecimal()?.takeIf { it > 0 }
    val k = km.trim().toIntOrNull()
    val valido = l != null && p != null && (km.isBlank() || k != null)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo repostaje") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    opciones.forEach { c ->
                        FilterChip(selected = combustible == c, onClick = { combustible = c }, label = { Text(c.etiqueta) })
                    }
                }
                OutlinedTextField(
                    value = litros,
                    onValueChange = { litros = it },
                    label = { Text("Litros") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = precio,
                    onValueChange = { precio = it },
                    label = { Text("Precio (€/L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = {
                        if (l != null && p != null) Text("Total: ${formatearDecimal(l * p, 2)} €")
                    }
                )
                OutlinedTextField(
                    value = km,
                    onValueChange = { km = it.filter(Char::isDigit) },
                    label = { Text("Km del cuentakilómetros") },
                    placeholder = { ultimo?.kmCuentakilometros?.let { Text("Último: $it") } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Depósito lleno", Modifier.weight(1f))
                    Switch(checked = lleno, onCheckedChange = { lleno = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valido,
                onClick = {
                    val ahora = Clock.System.now().toEpochMilliseconds()
                    onGuardar(
                        Repostaje(
                            id = ahora,
                            fechaMs = ahora,
                            combustible = combustible,
                            litros = l ?: return@TextButton,
                            precioLitro = p ?: return@TextButton,
                            kmCuentakilometros = k,
                            lleno = lleno
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
