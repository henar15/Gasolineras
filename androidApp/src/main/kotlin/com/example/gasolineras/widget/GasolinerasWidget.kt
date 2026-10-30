package com.example.gasolineras.widget

import android.content.Context
import android.content.res.Configuration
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
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.gasolineras.MainActivity
import com.example.gasolineras.R
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceUnit
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.theme.WidgetColors
import com.example.gasolineras.core.theme.widgetColors
import com.example.gasolineras.core.ui.components.loadFormatTexts
import com.example.gasolineras.core.ui.components.shape
import com.example.gasolineras.core.utils.FormatTexts
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.priceParts
import com.example.gasolineras.features.explore.ui.ExploreUiState
import kotlin.math.roundToInt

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
        // The words of the current language are read before composing: the resources load asynchronously.
        val texts = loadFormatTexts()
        provideContent {
            // A newly placed widget has no state yet: it starts with the last global snapshot.
            val data = WidgetData.from(currentState<Preferences>()) ?: WidgetData.read(context)
            GlanceTheme { Content(data, texts) }
        }
    }

    @Composable
    private fun Content(data: WidgetData?, texts: FormatTexts) {
        val context = LocalContext.current
        val dark = context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        // The app's own cream background and texts (not the system's dynamic colors), day and night.
        val day = widgetColors(dark = false, highContrast = false)
        val night = widgetColors(dark = true, highContrast = false)
        val text = ColorProvider(day.onSurface, night.onSurface)
        val label = TextStyle(color = ColorProvider(day.onSurfaceVariant, night.onSurfaceVariant), fontSize = 12.sp)
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(day.surface, night.surface))
                .cornerRadius(24.dp)
                // Compact: it has to fit in a single row of icons (3x1).
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(actionStartActivity<MainActivity>())
                .semantics { contentDescription = data?.description(context, texts) ?: context.getString(R.string.widget_open_app) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (data == null) {
                Column {
                    Text(context.getString(R.string.widget_title), style = TextStyle(color = text, fontSize = 14.sp))
                    Text(context.getString(R.string.widget_empty), style = label)
                }
                return@Row
            }
            val colors = if (dark) night else day
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FamilyMark(data.fuel, colors, context.resources.displayMetrics.density)
                    Text(context.getString(R.string.widget_cheapest, texts.fuelLabel(data.fuel)), style = label, maxLines = 1)
                }
                Text(
                    listOfNotNull(texts.favoriteName(data.name), data.distanceKm?.let { formatDistance(it) })
                        .joinToString(" · "),
                    style = TextStyle(color = text, fontSize = 14.sp),
                    maxLines = 1
                )
            }
            PricePanel(data, colors, context.resources.displayMetrics.density)
        }
    }

    /** The family's label shape before the fuel name; a fuel without a family shape shows nothing. */
    @Composable
    private fun FamilyMark(fuel: FuelType, colors: WidgetColors, density: Float) {
        val shape = fuel.family.shape ?: return
        val family = colors.families[fuel.family]
        val sizePx = (SHAPE_SIZE_DP * density).roundToInt()
        Image(
            provider = ImageProvider(familyShapeBitmap(shape, sizePx, family.panelStart, family.panelOutline, density)),
            contentDescription = null,
            modifier = GlanceModifier.size(SHAPE_SIZE_DP.dp)
        )
        Spacer(GlanceModifier.width(6.dp))
    }

    /**
     * The price on the family's panel: "1,59" and the thousandth smaller and on top, as two texts in a row (Glance has
     * no baseline shift). The panel itself is a bitmap with the gradient.
     */
    @Composable
    private fun PricePanel(data: WidgetData, colors: WidgetColors, density: Float) {
        val family = colors.families[data.fuel.family]
        val panel = panelBitmap(
            widthPx = (PANEL_WIDTH_DP * density).roundToInt(),
            heightPx = (PANEL_HEIGHT_DP * density).roundToInt(),
            radiusPx = PANEL_RADIUS_DP * density,
            stops = colors.panelStops(data.fuel.family),
            outline = family.panelOutline,
            strokePx = 1.5f * density
        )
        val figures = ColorProvider(family.onPanel)
        val parts = priceParts(data.price)
        Box(
            modifier = GlanceModifier
                .size(PANEL_WIDTH_DP.dp, PANEL_HEIGHT_DP.dp)
                .background(ImageProvider(panel)),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(parts.main, style = TextStyle(color = figures, fontSize = 22.sp, fontWeight = FontWeight.Medium))
                Text(parts.thousandth.toString(), style = TextStyle(color = figures, fontSize = 14.sp))
            }
        }
    }

    companion object {
        /** Stores the cheapest of [state] and repaints the placed widgets. */
        suspend fun refresh(context: Context, state: ExploreUiState) {
            val cheapest = state.results.minByOrNull { it.price } ?: return
            WidgetData(
                fuel = state.filters.fuel,
                name = cheapest.station.brandLabel,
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

/** Size of the family shape and of the price panel, in dp. */
private const val SHAPE_SIZE_DP = 12
private const val PANEL_WIDTH_DP = 96
private const val PANEL_HEIGHT_DP = 44
private const val PANEL_RADIUS_DP = 12f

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
    /** Spoken unit of the price: liter or kilo depending on the fuel. */
    private fun spokenUnit(context: Context): String = context.getString(
        when (fuel.priceUnit) {
            PriceUnit.PER_LITER -> R.string.widget_unit_liter
            PriceUnit.PER_KILOGRAM -> R.string.widget_unit_kilo
        }
    )

    fun description(context: Context, texts: FormatTexts): String {
        val station = texts.favoriteName(name)
        val amount = formatDecimal(price, 3)
        val unit = spokenUnit(context)
        val fuelName = texts.fuelLabel(fuel)
        return distanceKm?.let {
            context.getString(R.string.widget_spoken_distance, station, amount, unit, fuelName, formatDistance(it))
        } ?: context.getString(R.string.widget_spoken, station, amount, unit, fuelName)
    }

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
