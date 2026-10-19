package com.example.gasolineras.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.data.repository.HistoricoRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.util.diferenciaPorDiaSemana
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.theme.LocalColoresPrecio
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock

/** Por debajo de esto (0,3 cent/L) el dia de la semana no importa. */
private const val DIFERENCIA_RELEVANTE = 0.003

private val NOMBRES = mapOf(
    DayOfWeek.MONDAY to "lunes", DayOfWeek.TUESDAY to "martes", DayOfWeek.WEDNESDAY to "miércoles",
    DayOfWeek.THURSDAY to "jueves", DayOfWeek.FRIDAY to "viernes", DayOfWeek.SATURDAY to "sábado",
    DayOfWeek.SUNDAY to "domingo"
)
private val INICIALES = mapOf(
    DayOfWeek.MONDAY to "L", DayOfWeek.TUESDAY to "M", DayOfWeek.WEDNESDAY to "X", DayOfWeek.THURSDAY to "J",
    DayOfWeek.FRIDAY to "V", DayOfWeek.SATURDAY to "S", DayOfWeek.SUNDAY to "D"
)

private sealed interface EstadoMejorDia {
    /** Aún no se ha visto la sección: se pinta el skeleton, pero no se pide nada. */
    data object Inicial : EstadoMejorDia
    data object Cargando : EstadoMejorDia
    data object Error : EstadoMejorDia
    data class Datos(val porDia: Map<DayOfWeek, Double>) : EstadoMejorDia
}

/**
 * Se calcula solo cuando la sección entra en pantalla: son 28 peticiones pequeñas (una por día) y
 * la ficha es un Column con scroll, así que componerla no basta para saber que se va a ver.
 * Compara cada día con la media de su propia semana, para que una subida general no lo enturbie.
 */
@Composable
internal fun MejorDia(gasolinera: Gasolinera, combustible: Combustible, historico: HistoricoRepository) {
    var estado by remember(gasolinera.id, combustible) { mutableStateOf<EstadoMejorDia>(EstadoMejorDia.Inicial) }
    var reintentos by remember(gasolinera.id, combustible) { mutableIntStateOf(0) }
    // De ida: una vez vista, cambiar de combustible recalcula aunque la sección no se mueva (si se
    // reiniciara, onGloballyPositioned podría no volver a llamarse y el skeleton se quedaría).
    var vista by remember(gasolinera.id) { mutableStateOf(false) }
    LaunchedEffect(gasolinera.id, combustible, reintentos, vista) {
        if (!vista) return@LaunchedEffect
        estado = EstadoMejorDia.Cargando
        val hoy = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        estado = runCatching { historico.diario(gasolinera, combustible, hoy) }.fold(
            onSuccess = { puntos -> EstadoMejorDia.Datos(diferenciaPorDiaSemana(puntos.map { it.fecha to it.precio })) },
            onFailure = { EstadoMejorDia.Error }
        )
    }

    val motion = MaterialTheme.motionScheme
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        // boundsInWindow recorta con los padres: fuera del scroll visible el alto es 0.
        modifier = Modifier.onGloballyPositioned { if (!vista && it.boundsInWindow().height > 0f) vista = true }
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "¿Qué día es más barato?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            AnimatedContent(
                targetState = estado,
                // Inicial y Cargando son el mismo skeleton: pasar de uno a otro no cruza nada.
                contentKey = { if (it is EstadoMejorDia.Inicial) EstadoMejorDia.Cargando else it },
                transitionSpec = {
                    (fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()))
                        .using(SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() })
                }
            ) { e ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (e) {
                        EstadoMejorDia.Inicial, EstadoMejorDia.Cargando -> SkeletonMejorDia()
                        EstadoMejorDia.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "No se pudo descargar el histórico.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { reintentos++ }) { Text("Reintentar") }
                        }
                        is EstadoMejorDia.Datos -> ResultadoMejorDia(e.porDia)
                    }
                }
            }
        }
    }
}

/** Misma forma que [ResultadoMejorDia]: dos líneas de texto y las siete barras con su inicial. */
@Composable
private fun SkeletonMejorDia() {
    val hueso = MaterialTheme.colorScheme.surfaceContainerHighest
    val alto = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.lineHeight.toDp() }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = "Calculando el día más barato" }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1f, 0.9f, 0.55f).forEach { ancho ->
                Box(Modifier.height(alto).fillMaxWidth(ancho).padding(vertical = 3.dp).background(hueso, RoundedCornerShape(4.dp)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            DayOfWeek.entries.forEach { d ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(30.dp))
                    Box(Modifier.width(20.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    Box(Modifier.height(30.dp), contentAlignment = Alignment.TopCenter) { Barra(10.dp, hueso) }
                    Text(
                        INICIALES.getValue(d),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultadoMejorDia(porDia: Map<DayOfWeek, Double>) {
    val mejor = porDia.minByOrNull { it.value }
    val peor = porDia.maxByOrNull { it.value }
    if (mejor == null || peor == null || porDia.size < 7) {
        Text(
            "No hay datos suficientes de las últimas semanas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    if (peor.value - mejor.value < DIFERENCIA_RELEVANTE) {
        Text(
            "Aquí el precio apenas cambia según el día: reposta cuando te venga bien.",
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    Text(
        "Suele estar más barata el ${NOMBRES.getValue(mejor.key)}: " +
            "${formatearDecimal(-mejor.value * 100, 1)} cént./L por debajo de la media de su semana. " +
            "El más caro, el ${NOMBRES.getValue(peor.key)}.",
        style = MaterialTheme.typography.bodyMedium
    )
    // Barras centradas en la media: hacia abajo lo barato, hacia arriba lo caro.
    val p = LocalColoresPrecio.current
    val maximo = porDia.values.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
    Row(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = DayOfWeek.entries.joinToString(", ") { d ->
                    val v = porDia[d] ?: 0.0
                    "${NOMBRES.getValue(d)} ${if (v <= 0) "menos" else "más"} ${formatearDecimal(abs(v) * 100, 1)} céntimos"
                }
            },
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        DayOfWeek.entries.forEach { d ->
            val v = porDia[d] ?: 0.0
            val alto = (abs(v) / maximo * 28).dp
            val color = when (d) {
                mejor.key -> p.barato
                peor.key -> p.caro
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(30.dp), contentAlignment = Alignment.BottomCenter) {
                    if (v > 0) Barra(alto, color)
                }
                Box(Modifier.width(20.dp).height(1.dp).background(MaterialTheme.colorScheme.outline))
                Box(Modifier.height(30.dp), contentAlignment = Alignment.TopCenter) {
                    if (v <= 0) Barra(alto, color)
                }
                Text(
                    INICIALES.getValue(d),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (d == mejor.key) FontWeight.Black else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun Barra(alto: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .width(14.dp)
            .height(alto.coerceAtLeast(2.dp))
            .background(color, RoundedCornerShape(4.dp))
    )
}
