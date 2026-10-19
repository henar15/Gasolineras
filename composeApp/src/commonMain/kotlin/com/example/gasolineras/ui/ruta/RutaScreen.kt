package com.example.gasolineras.ui.ruta

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.data.remote.Lugar
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.util.GasolineraEnRuta
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.TramoSinEstacion
import com.example.gasolineras.platform.MapaGasolineras
import com.example.gasolineras.platform.PuntoMapa
import com.example.gasolineras.ui.componentes.ChipCombustible
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.componentes.rememberHaptica
import com.example.gasolineras.ui.theme.Iconos
import com.example.gasolineras.ui.componentes.PantallaHerramienta
import com.example.gasolineras.ui.componentes.PildoraPrecio
import com.example.gasolineras.ui.componentes.nivelPrecio
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.format.formatoTitulo
import com.example.gasolineras.ui.list.EstadoUbicacion
import com.example.gasolineras.ui.list.FilaCombustibles
import kotlin.math.roundToInt
import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.estadoApertura
import com.example.gasolineras.ui.componentes.LogoMarca
import com.example.gasolineras.ui.format.textoApertura
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Se avisa si un tramo sin gasolineras se come mas de esto de la autonomia (margen de reserva). */
private const val FRACCION_AUTONOMIA_SEGURA = 0.8

@Composable
fun RutaScreen(
    viewModel: RutaViewModel,
    ubicacion: EstadoUbicacion,
    vehiculo: Vehiculo,
    onGasolineraClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val posicion = ubicacion as? EstadoUbicacion.Disponible
    LaunchedEffect(posicion) { viewModel.onUbicacion(posicion?.let { PuntoGeo(it.latitud, it.longitud) }) }

    val haptica = rememberHaptica()

    PantallaHerramienta(titulo = "Gasolineras en mi ruta", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoLugar(
                    etiqueta = "Desde",
                    texto = state.textoOrigen,
                    vacio = if (posicion != null) "Tu ubicación" else "Elige el origen",
                    // Origen null = salir desde la ubicación: se dice con el icono, no solo con texto.
                    iconoVacio = if (posicion != null && state.origen == null) Iconos.MyLocation else null,
                    onTexto = { viewModel.onTexto(Extremo.ORIGEN, it) },
                    onFoco = { viewModel.onEditar(Extremo.ORIGEN) },
                    onBorrar = { viewModel.onElegir(Extremo.ORIGEN, null) }
                )
                CampoLugar(
                    etiqueta = "Hasta",
                    texto = state.textoDestino,
                    vacio = "Ciudad, pueblo o dirección",
                    onTexto = { viewModel.onTexto(Extremo.DESTINO, it) },
                    onFoco = { viewModel.onEditar(Extremo.DESTINO) },
                    onBorrar = { viewModel.onTexto(Extremo.DESTINO, "") }
                )
            }

            val editando = state.editando
            if (editando != null && (state.sugerencias.isNotEmpty() || state.buscando || editando == Extremo.ORIGEN)) {
                Sugerencias(
                    sugerencias = state.sugerencias,
                    buscando = state.buscando,
                    ofrecerUbicacion = editando == Extremo.ORIGEN && posicion != null,
                    onElegir = { viewModel.onElegir(editando, it) }
                )
                return@Column
            }

            Spacer(Modifier.height(8.dp))
            FilaCombustibles(
                seleccionado = state.combustible,
                onChange = {
                    haptica.seleccion()
                    viewModel.onCombustible(it)
                },
                sobreMapa = false,
                margen = 16.dp
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("A menos de", style = MaterialTheme.typography.labelLarge)
                DESVIOS_KM.forEach { km ->
                    ChipCombustible(
                        texto = "${km.roundToInt()} km",
                        seleccionado = state.desvioKm == km,
                        onClick = {
                            if (state.desvioKm != km) {
                                haptica.seleccion()
                                viewModel.onDesvio(km)
                            }
                        },
                        sobreMapa = false
                    )
                }
            }

            val ruta = state.ruta
            val error = state.error
            when {
                state.calculando -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    LoadingIndicator(Modifier.size(64.dp))
                    Text("Calculando la ruta y buscando gasolineras…", style = MaterialTheme.typography.bodyLarge)
                }
                error != null -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    Text(error, style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = viewModel::calcular) { Text("Reintentar") }
                }
                ruta == null -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    Icon(
                        Iconos.Directions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        "Planifica tu ruta",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Elige el destino y te enseño las gasolineras del combustible que eches a lo largo del " +
                            "camino, dónde está la más barata y los tramos sin ninguna (útil con GLP).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                else -> ResultadoRuta(state, posicion, vehiculo, onGasolineraClick)
            }
        }
    }
}

@Composable
private fun CampoLugar(
    etiqueta: String,
    texto: String,
    vacio: String,
    iconoVacio: ImageVector? = null,
    onTexto: (String) -> Unit,
    onFoco: () -> Unit,
    onBorrar: () -> Unit
) {
    // Con TextFieldState para poder dejar la etiqueta siempre arriba (alwaysMinimize): así el texto
    // de ayuda («Tu ubicación») se ve sin enfocar. El ViewModel sigue mandando: si cambia el texto
    // desde fuera (elegir sugerencia, borrar) se copia aquí; lo que se teclea se le envía.
    // Los valores enviados aún sin eco: al volver del ViewModel no deben pisar lo tecleado después
    // (con escritura rápida el eco de "Tol" llega cuando el campo ya dice "Tole").
    val estado = rememberTextFieldState(texto)
    val enviados = remember { ArrayDeque<String>() }
    // Lo que ha puesto el ViewModel (o el valor inicial): no se le devuelve como si fuera tecleado.
    val externo = remember { arrayOf<String?>(texto) }
    val alTeclear by rememberUpdatedState(onTexto)
    LaunchedEffect(texto) {
        val eco = enviados.indexOf(texto)
        if (eco >= 0) {
            repeat(eco + 1) { enviados.removeFirst() }
        } else if (estado.text.toString() != texto) {
            enviados.clear()
            externo[0] = texto
            estado.setTextAndPlaceCursorAtEnd(texto)
        }
    }
    LaunchedEffect(estado) {
        snapshotFlow { estado.text.toString() }.collect {
            if (it == externo[0]) {
                externo[0] = null
            } else {
                externo[0] = null
                enviados.addLast(it)
                alTeclear(it)
            }
        }
    }
    OutlinedTextField(
        state = estado,
        label = { Text(etiqueta) },
        labelPosition = TextFieldLabelPosition.Attached(alwaysMinimize = true),
        placeholder = { Text(vacio, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = if (iconoVacio != null && texto.isEmpty()) {
            { Icon(iconoVacio, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = onBorrar) { Icon(Icons.Filled.Clear, contentDescription = "Borrar $etiqueta") }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) onFoco() }
    )
}

@Composable
private fun Sugerencias(
    sugerencias: List<Lugar>,
    buscando: Boolean,
    ofrecerUbicacion: Boolean,
    onElegir: (Lugar?) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        if (buscando) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        LazyColumn {
            if (ofrecerUbicacion) {
                item {
                    FilaSugerencia("Tu ubicación", "Salir desde donde estás ahora") { onElegir(null) }
                }
            }
            items(sugerencias) { lugar ->
                FilaSugerencia(lugar.nombre, lugar.detalle) { onElegir(lugar) }
            }
        }
    }
}

@Composable
private fun FilaSugerencia(titulo: String, detalle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            if (detalle.isNotBlank()) {
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    HorizontalDivider()
}

// --------------------------------------------------------------- resultado

@Composable
private fun ResultadoRuta(
    state: RutaUiState,
    posicion: EstadoUbicacion.Disponible?,
    vehiculo: Vehiculo,
    onGasolineraClick: (String) -> Unit
) {
    val ruta = state.ruta ?: return
    val precios = remember(state.estaciones) { state.estaciones.map { it.precio }.sorted() }
    val barato = precios.getOrNull(precios.size / 4)
    val caro = precios.getOrNull(precios.size * 3 / 4)
    var seleccion by rememberSaveable(ruta) { mutableStateOf<String?>(null) }
    val puntos = remember(state.estaciones, barato, caro) {
        state.estaciones.mapNotNull { e ->
            val lat = e.gasolinera.latitud ?: return@mapNotNull null
            val lon = e.gasolinera.longitud ?: return@mapNotNull null
            PuntoMapa(
                e.gasolinera.id, lat, lon, formatearDecimal(e.precio, 3), nivelPrecio(e.precio, barato, caro),
                marca = e.gasolinera.marca, precio = e.precio
            )
        }
    }
    val lista = rememberLazyListState()
    // Tocar un punto del mapa lleva a su fila (cabecera = 2 elementos antes de las gasolineras).
    LaunchedEffect(seleccion) {
        val i = state.estaciones.indexOfFirst { it.gasolinera.id == seleccion }
        if (i >= 0) lista.animateScrollToItem(i + 2)
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(top = 8.dp)) {
        val altoMapa = maxHeight * 0.42f
        Column {
            MapaGasolineras(
                puntos = puntos,
                usuario = posicion?.let { it.latitud to it.longitud },
                ruta = ruta.puntos,
                seleccionado = seleccion,
                onPuntoClick = { seleccion = it },
                claveEncuadre = ruta,
                modifier = Modifier.fillMaxWidth().height(altoMapa)
            )
            LazyColumn(
                state = lista,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.background(MaterialTheme.colorScheme.surface).navigationBarsPadding()
            ) {
                item { Resumen(state, ruta.km, ruta.minutos, onGasolineraClick) }
                item { Autonomia(state.tramos, state.combustible, vehiculo, ruta.km) }
                items(state.estaciones, key = { it.gasolinera.id }) { e ->
                    FilaEnRuta(
                        e = e,
                        nivel = nivelPrecio(e.precio, barato, caro),
                        seleccionada = e.gasolinera.id == seleccion,
                        onClick = { onGasolineraClick(e.gasolinera.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun Resumen(state: RutaUiState, km: Double, minutos: Double, onGasolineraClick: (String) -> Unit) {
    val horas = (minutos / 60).toInt()
    val resto = (minutos % 60).roundToInt()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "${state.estaciones.size} gasolineras de ${state.combustible.etiqueta}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )
        Text(
            "${km.roundToInt()} km · ${if (horas > 0) "$horas h " else ""}$resto min · " +
                "a menos de ${state.desvioKm.roundToInt()} km de la carretera",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.masBarata?.let { m ->
            Text(
                "La más barata: ${m.gasolinera.rotulo.ifBlank { "Gasolinera" }} en el km ${m.kmRuta.roundToInt()} " +
                    "(${formatearPrecio(m.precio)})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onGasolineraClick(m.gasolinera.id) }
            )
        }
    }
}

/**
 * Tramos sin gasolineras del combustible. Con GLP en un bifuel se compara con la autonomia de GLP;
 * con el resto, con la del deposito principal. Se avisa con margen: llegar con la reserva no vale.
 */
@Composable
private fun Autonomia(tramos: List<TramoSinEstacion>, combustible: Combustible, vehiculo: Vehiculo, kmTotal: Double) {
    if (tramos.isEmpty()) return
    val esGlp = combustible == Combustible.GLP
    val autonomia = if (esGlp) vehiculo.autonomiaGlpKm else vehiculo.litrosDeposito / vehiculo.consumoL100 * 100.0
    val conocida = !esGlp || vehiculo.bifuelGlp
    // Los tramos entre dos gasolineras son los que obligan a llenar antes; salida y destino se informan aparte.
    val interiores = tramos.filter { it.desde != null && it.hasta != null }
    val largo = (interiores.ifEmpty { tramos }).maxByOrNull { it.km } ?: return
    val peligrosos = if (conocida) interiores.filter { it.km > autonomia * FRACCION_AUTONOMIA_SEGURA } else emptyList()
    val sinNinguna = tramos.size == 1 && tramos.single().desde == null && tramos.single().hasta == null

    val (fondo, texto) = if (peligrosos.isNotEmpty() || sinNinguna) {
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(color = fondo, contentColor = texto, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (peligrosos.isNotEmpty() || sinNinguna) {
                    Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (esGlp) "Autonomía con GLP" else "Tramos sin gasolinera",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            when {
                sinNinguna -> Text(
                    "No hay ninguna en ${kmTotal.roundToInt()} km. Prueba con más desvío o sal con el depósito lleno.",
                    style = MaterialTheme.typography.bodyMedium
                )
                else -> {
                    Text(
                        "Tramo más largo sin ninguna: ${largo.km.roundToInt()} km" +
                            (largo.desde?.let { " (desde ${nombre(it)}, km ${it.kmRuta.roundToInt()})" } ?: "") + ".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    tramos.firstOrNull()?.let { primero ->
                        Text(
                            "La primera está a ${primero.km.roundToInt()} km de la salida; " +
                                "desde la última quedan ${tramos.last().km.roundToInt()} km hasta el destino.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (!conocida) {
                        Text(
                            "Activa «Coche bifuel (GLP)» en Ajustes para comprobar si te llega la autonomía.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else if (peligrosos.isEmpty()) {
                        Text(
                            "Con tu autonomía (unos ${autonomia.roundToInt()} km) llegas sin problema entre gasolineras.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        peligrosos.forEach { t ->
                            Text(
                                "⚠ ${t.km.roundToInt()} km sin ninguna: llena en ${t.desde?.let(::nombre)} " +
                                    "(km ${t.desde?.kmRuta?.roundToInt()}). Tu autonomía es de unos ${autonomia.roundToInt()} km.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun nombre(e: GasolineraEnRuta): String {
    val rotulo = e.gasolinera.rotulo.ifBlank { "Gasolinera" }
    val localidad = e.gasolinera.localidad.formatoTitulo()
    return if (localidad.isBlank()) rotulo else "$rotulo ($localidad)"
}

@Composable
private fun FilaEnRuta(e: GasolineraEnRuta, nivel: NivelPrecio, seleccionada: Boolean, onClick: () -> Unit) {
    val g = e.gasolinera
    val rotulo = g.rotulo.ifBlank { "Gasolinera" }
    val localidad = g.localidad.formatoTitulo()
    val ahora = remember(g.id, g.horario) { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }
    val estadoAperturaActual = remember(g.id, g.horario) { estadoApertura(g.horario, ahora) }
    val etiquetaApertura = estadoAperturaActual?.let { textoApertura(it) } ?: if (g.abre24h) "Abierta · 24 h" else null

    val coloresPrecio = LocalColoresPrecio.current
    val dotColor = when (estadoAperturaActual) {
        EstadoApertura.Abierta24h -> coloresPrecio.barato
        is EstadoApertura.Abierta -> {
            val minActual = ahora.hour * 60 + ahora.minute
            val diff = estadoAperturaActual.cierraMin - minActual
            val minutosRestantes = if (diff <= 0) diff + 24 * 60 else diff
            if (minutosRestantes in 1..60) coloresPrecio.aviso else coloresPrecio.barato
        }
        is EstadoApertura.Cerrada -> coloresPrecio.caro
        null -> if (g.abre24h) coloresPrecio.barato else null
    }

    val descripcion = buildList {
        add("Kilómetro ${e.kmRuta.roundToInt()}")
        add(rotulo)
        if (localidad.isNotBlank()) add(localidad)
        add(formatearPrecio(e.precio))
        add("a ${formatearDistancia(e.desvioKm)} de la ruta")
        etiquetaApertura?.let(::add)
    }.joinToString(", ")
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionada) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clearAndSetSemantics { contentDescription = descripcion },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LogoMarca(rotulo = g.rotulo, size = 36.dp)

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    rotulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (localidad.isNotBlank()) {
                    Text(
                        localidad,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = "km ${e.kmRuta.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text(
                            text = "+${formatearDistancia(e.desvioKm)} desvío",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (dotColor != null && etiquetaApertura != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(dotColor, CircleShape)
                                )
                                Text(
                                    text = etiquetaApertura,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            PildoraPrecio(precio = e.precio, nivel = nivel)
        }
    }
}
