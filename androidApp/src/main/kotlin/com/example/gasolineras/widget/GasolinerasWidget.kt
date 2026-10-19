package com.example.gasolineras.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.gasolineras.MainActivity
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.features.explore.ui.ExploreUiState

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
            val data = WidgetData.from(currentState<Preferences>()) ?: WidgetData.read(context)
            GlanceTheme { Content(data) }
        }
    }

    @Composable
    private fun Content(data: WidgetData?) {
        val colors = GlanceTheme.colors
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(colors.primaryContainer)
                .cornerRadius(24.dp)
                // Compacto: tiene que caber en una sola fila de iconos (3x1).
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(actionStartActivity<MainActivity>())
                .semantics { contentDescription = data?.description() ?: "Abrir Gasolineras" },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val label = TextStyle(color = colors.onPrimaryContainer, fontSize = 12.sp)
            if (data == null) {
                Text("Gasolineras", style = label.copy(fontWeight = FontWeight.Bold))
                Text("Abre la app para ver la m\u00e1s barata cerca", style = label)
                return@Column
            }
            Text("M\u00e1s barata \u00b7 ${data.fuel}", style = label, maxLines = 1)
            Text(
                "${formatDecimal(data.price, 3)} \u20ac/L",
                style = TextStyle(color = colors.onPrimaryContainer, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                listOfNotNull(data.name, data.distanceKm?.let { formatDistance(it) }).joinToString(" \u00b7 "),
                style = label.copy(fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }

    companion object {
        /** Guarda la mas barata de [state] y repinta los widgets colocados. */
        suspend fun refresh(context: Context, state: ExploreUiState) {
            val cheapest = state.results.minByOrNull { it.price } ?: return
            WidgetData(
                fuel = state.filters.fuel.label,
                name = cheapest.station.brandLabel.ifBlank { "Gasolinera" },
                price = cheapest.price,
                distanceKm = cheapest.distanceKm
            ).let { data ->
                data.save(context)
                val manager = GlanceAppWidgetManager(context)
                for (id in manager.getGlanceIds(GasolinerasWidget::class.java)) {
                    updateAppWidgetState(context, id) { prefs -> data.write(prefs) }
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
data class WidgetData(
    val fuel: String,
    val name: String,
    val price: Double,
    val distanceKm: Double?
) {
    fun description(): String =
        "M\u00e1s barata cerca: $name, ${formatDecimal(price, 3)} euros por litro de $fuel" +
            (distanceKm?.let { ", a ${formatDistance(it)}" } ?: "")

    fun write(prefs: MutablePreferences) {
        prefs[K_FUEL] = fuel
        prefs[K_NAME] = name
        prefs[K_PRICE] = price
        prefs[K_DISTANCE] = distanceKm ?: -1.0
    }

    /** Instantanea global (SharedPreferences) para widgets que se colocan despues. */
    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("combustible", fuel)
            .putString("nombre", name)
            .putFloat("precio", price.toFloat())
            .putFloat("distancia", distanceKm?.toFloat() ?: -1f)
            .apply()
    }

    companion object {
        private const val PREFS = "widget"
        private val K_FUEL = stringPreferencesKey("combustible")
        private val K_NAME = stringPreferencesKey("nombre")
        private val K_PRICE = doublePreferencesKey("precio")
        private val K_DISTANCE = doublePreferencesKey("distancia")

        fun from(prefs: Preferences): WidgetData? {
            val name = prefs[K_NAME] ?: return null
            return WidgetData(
                fuel = prefs[K_FUEL].orEmpty(),
                name = name,
                price = prefs[K_PRICE] ?: return null,
                distanceKm = prefs[K_DISTANCE]?.takeIf { it >= 0.0 }
            )
        }

        fun read(context: Context): WidgetData? {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val name = p.getString("nombre", null) ?: return null
            return WidgetData(
                fuel = p.getString("combustible", "").orEmpty(),
                name = name,
                // Float basta para 3 decimales; se redondea al leer para no arrastrar 1.6539999.
                price = kotlin.math.round(p.getFloat("precio", 0f) * 1000.0) / 1000.0,
                distanceKm = p.getFloat("distancia", -1f).takeIf { it >= 0f }?.toDouble()
            )
        }
    }
}
