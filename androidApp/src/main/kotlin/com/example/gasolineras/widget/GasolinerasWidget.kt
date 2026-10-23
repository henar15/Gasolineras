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
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceUnit
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.features.explore.ui.ExploreUiState

/**
 * "Cheapest nearby" widget: shows the cheapest station of the last list the app computed (same fuel, radius and
 * filters). It downloads nothing nor asks for location in the background: it refreshes every time the app recomputes
 * results. Tapping it opens the app.
 */
class GasolinerasWidget : GlanceAppWidget() {

    // Own state of each widget: read on each paint with currentState(). Before, the data was read once in
    // provideGlance and an already open session kept showing the old ones when changing fuel.
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // A newly placed widget has no state yet: it starts with the last global snapshot.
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
                // Compact: it has to fit in a single row of icons (3x1).
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(actionStartActivity<MainActivity>())
                .semantics { contentDescription = data?.description() ?: "Abrir Gasolineras" },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val label = TextStyle(color = colors.onPrimaryContainer, fontSize = 12.sp)
            if (data == null) {
                Text("Gasolineras", style = label.copy(fontWeight = FontWeight.Bold))
                Text("Abre la app para ver la más barata cerca", style = label)
                return@Column
            }
            Text("Más barata · ${data.fuel.label}", style = label, maxLines = 1)
            Text(
                formatPrice(data.price, data.fuel),
                style = TextStyle(color = colors.onPrimaryContainer, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                listOfNotNull(data.name, data.distanceKm?.let { formatDistance(it) }).joinToString(" · "),
                style = label.copy(fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }

    companion object {
        /** Stores the cheapest of [state] and repaints the placed widgets. */
        suspend fun refresh(context: Context, state: ExploreUiState) {
            val cheapest = state.results.minByOrNull { it.price } ?: return
            WidgetData(
                fuel = state.filters.fuel,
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

/** Minimal snapshot in SharedPreferences: the only thing the widget needs to paint. */
data class WidgetData(
    val fuel: FuelType,
    val name: String,
    val price: Double,
    val distanceKm: Double?
) {
    /** Spoken unit of the price, in Spanish: «litro» or «kilo» depending on the fuel. */
    private fun spokenUnit(): String = when (fuel.priceUnit) {
        PriceUnit.PER_LITER -> "litro"
        PriceUnit.PER_KILOGRAM -> "kilo"
    }

    fun description(): String =
        "Más barata cerca: $name, ${formatDecimal(price, 3)} euros por ${spokenUnit()} de ${fuel.label}" +
            (distanceKm?.let { ", a ${formatDistance(it)}" } ?: "")

    fun write(prefs: MutablePreferences) {
        prefs[K_FUEL] = fuel.name
        prefs[K_NAME] = name
        prefs[K_PRICE] = price
        prefs[K_DISTANCE] = distanceKm ?: -1.0
    }

    /** Global snapshot (SharedPreferences) for widgets placed later. */
    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("combustible", fuel.name)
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

        /** The stored [FuelType] name, or null if it is absent or unknown. */
        private fun fuelOf(name: String?): FuelType? = FuelType.entries.firstOrNull { it.name == name }

        fun from(prefs: Preferences): WidgetData? {
            val name = prefs[K_NAME] ?: return null
            return WidgetData(
                fuel = fuelOf(prefs[K_FUEL]) ?: return null,
                name = name,
                price = prefs[K_PRICE] ?: return null,
                distanceKm = prefs[K_DISTANCE]?.takeIf { it >= 0.0 }
            )
        }

        fun read(context: Context): WidgetData? {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val name = p.getString("nombre", null) ?: return null
            return WidgetData(
                fuel = fuelOf(p.getString("combustible", null)) ?: return null,
                name = name,
                // Float is enough for 3 decimals; it is rounded on reading so as not to drag along 1.6539999.
                price = kotlin.math.round(p.getFloat("precio", 0f) * 1000.0) / 1000.0,
                distanceKm = p.getFloat("distancia", -1f).takeIf { it >= 0f }?.toDouble()
            )
        }
    }
}
