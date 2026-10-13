package com.example.gasolineras.widget

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.gasolineras.MainActivity
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.format.formatearDistancia
import com.example.gasolineras.ui.list.GasolinerasUiState

/**
 * Widget "La mas barata cerca": muestra la gasolinera mas barata de la ultima lista que calculo la app
 * (mismo combustible, radio y filtros). No descarga nada ni pide ubicacion en segundo plano: se refresca
 * cada vez que la app recalcula resultados. Tocarlo abre la app.
 */
class GasolinerasWidget : GlanceAppWidget() {

    // Estado propio de cada widget: se lee en cada pintado con currentState(). Antes los datos se leian
    // una vez en provideGlance y una sesion ya abierta seguia mostrando los viejos al cambiar de combustible.
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // Un widget recien colocado aun no tiene estado: se arranca con la ultima instantanea global.
            val datos = DatosWidget.desde(currentState<Preferences>()) ?: DatosWidget.leer(context)
            GlanceTheme { Contenido(datos) }
        }
    }

    @Composable
    private fun Contenido(datos: DatosWidget?) {
        val colores = GlanceTheme.colors
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(colores.primaryContainer)
                .cornerRadius(24.dp)
                // Compacto: tiene que caber en una sola fila de iconos (3x1).
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(actionStartActivity<MainActivity>())
                .semantics { contentDescription = datos?.descripcion() ?: "Abrir Gasolineras" },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val etiqueta = TextStyle(color = colores.onPrimaryContainer, fontSize = 12.sp)
            if (datos == null) {
                Text("Gasolineras", style = etiqueta.copy(fontWeight = FontWeight.Bold))
                Text("Abre la app para ver la m\u00e1s barata cerca", style = etiqueta)
                return@Column
            }
            Text("M\u00e1s barata \u00b7 ${datos.combustible}", style = etiqueta, maxLines = 1)
            Text(
                "${formatearDecimal(datos.precio, 3)} \u20ac/L",
                style = TextStyle(color = colores.onPrimaryContainer, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                listOfNotNull(datos.nombre, datos.distanciaKm?.let { formatearDistancia(it) }).joinToString(" \u00b7 "),
                style = etiqueta.copy(fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }

    companion object {
        /** Guarda la mas barata de [state] y repinta los widgets colocados. */
        suspend fun actualizar(context: Context, state: GasolinerasUiState) {
            val masBarata = state.resultados.minByOrNull { it.precio } ?: return
            DatosWidget(
                combustible = state.filtros.combustible.etiqueta,
                nombre = masBarata.gasolinera.rotulo.ifBlank { "Gasolinera" },
                precio = masBarata.precio,
                distanciaKm = masBarata.distanciaKm
            ).let { datos ->
                datos.guardar(context)
                val manager = GlanceAppWidgetManager(context)
                for (id in manager.getGlanceIds(GasolinerasWidget::class.java)) {
                    updateAppWidgetState(context, id) { prefs -> datos.escribir(prefs) }
                    GasolinerasWidget().update(context, id)
                }
            }
        }
    }
}

class GasolinerasWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GasolinerasWidget()
}

/** Instantanea minima en SharedPreferences: lo unico que el widget necesita pintar. */
data class DatosWidget(
    val combustible: String,
    val nombre: String,
    val precio: Double,
    val distanciaKm: Double?
) {
    fun descripcion(): String =
        "M\u00e1s barata cerca: $nombre, ${formatearDecimal(precio, 3)} euros por litro de $combustible" +
            (distanciaKm?.let { ", a ${formatearDistancia(it)}" } ?: "")

    fun escribir(prefs: MutablePreferences) {
        prefs[K_COMBUSTIBLE] = combustible
        prefs[K_NOMBRE] = nombre
        prefs[K_PRECIO] = precio
        prefs[K_DISTANCIA] = distanciaKm ?: -1.0
    }

    /** Instantanea global (SharedPreferences) para widgets que se colocan despues. */
    fun guardar(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("combustible", combustible)
            .putString("nombre", nombre)
            .putFloat("precio", precio.toFloat())
            .putFloat("distancia", distanciaKm?.toFloat() ?: -1f)
            .apply()
    }

    companion object {
        private const val PREFS = "widget"
        private val K_COMBUSTIBLE = stringPreferencesKey("combustible")
        private val K_NOMBRE = stringPreferencesKey("nombre")
        private val K_PRECIO = doublePreferencesKey("precio")
        private val K_DISTANCIA = doublePreferencesKey("distancia")

        fun desde(prefs: Preferences): DatosWidget? {
            val nombre = prefs[K_NOMBRE] ?: return null
            return DatosWidget(
                combustible = prefs[K_COMBUSTIBLE].orEmpty(),
                nombre = nombre,
                precio = prefs[K_PRECIO] ?: return null,
                distanciaKm = prefs[K_DISTANCIA]?.takeIf { it >= 0.0 }
            )
        }

        fun leer(context: Context): DatosWidget? {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val nombre = p.getString("nombre", null) ?: return null
            return DatosWidget(
                combustible = p.getString("combustible", "").orEmpty(),
                nombre = nombre,
                // Float basta para 3 decimales; se redondea al leer para no arrastrar 1.6539999.
                precio = kotlin.math.round(p.getFloat("precio", 0f) * 1000.0) / 1000.0,
                distanciaKm = p.getFloat("distancia", -1f).takeIf { it >= 0f }?.toDouble()
            )
        }
    }
}
