package com.example.gasolineras.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.utils.FormatTexts
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.fmt_at
import com.example.gasolineras.resources.fmt_closed_opens
import com.example.gasolineras.resources.fmt_closes_at
import com.example.gasolineras.resources.fmt_default_profile_name
import com.example.gasolineras.resources.fmt_diesel_phrase
import com.example.gasolineras.resources.fmt_gasoline_phrase
import com.example.gasolineras.resources.fmt_hours_24
import com.example.gasolineras.resources.fmt_on_day
import com.example.gasolineras.resources.fmt_open_24h
import com.example.gasolineras.resources.fmt_opens_until_midnight
import com.example.gasolineras.resources.fmt_schedule_missing
import com.example.gasolineras.resources.fmt_schedule_open_24h
import com.example.gasolineras.resources.fmt_scope_area
import com.example.gasolineras.resources.fmt_scope_country
import com.example.gasolineras.resources.fmt_scope_near
import com.example.gasolineras.resources.fmt_short_closes
import com.example.gasolineras.resources.fmt_short_opens
import com.example.gasolineras.resources.fmt_station_one
import com.example.gasolineras.resources.fmt_stations_many
import com.example.gasolineras.resources.fmt_stations_none
import com.example.gasolineras.resources.fuel_adblue
import com.example.gasolineras.resources.fuel_ammonia
import com.example.gasolineras.resources.fuel_bioethanol
import com.example.gasolineras.resources.fuel_biodiesel
import com.example.gasolineras.resources.fuel_biogas_cng
import com.example.gasolineras.resources.fuel_biogas_lng
import com.example.gasolineras.resources.fuel_cng
import com.example.gasolineras.resources.fuel_diesel_a
import com.example.gasolineras.resources.fuel_diesel_b
import com.example.gasolineras.resources.fuel_diesel_premium
import com.example.gasolineras.resources.fuel_gasoline_95_e10
import com.example.gasolineras.resources.fuel_gasoline_95_e25
import com.example.gasolineras.resources.fuel_gasoline_95_e5
import com.example.gasolineras.resources.fuel_gasoline_95_e5_premium
import com.example.gasolineras.resources.fuel_gasoline_95_e85
import com.example.gasolineras.resources.fuel_gasoline_98_e10
import com.example.gasolineras.resources.fuel_gasoline_98_e5
import com.example.gasolineras.resources.fuel_hydrogen
import com.example.gasolineras.resources.fuel_lng
import com.example.gasolineras.resources.fuel_lpg
import com.example.gasolineras.resources.fuel_methanol
import com.example.gasolineras.resources.fuel_renewable_diesel
import com.example.gasolineras.resources.fuel_renewable_gasoline
import com.example.gasolineras.resources.sort_best
import com.example.gasolineras.resources.sort_distance
import com.example.gasolineras.resources.sort_price
import com.example.gasolineras.resources.station_generic_name
import com.example.gasolineras.resources.weekday_names
import com.example.gasolineras.resources.weekday_names_short
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * The texts of the formatting functions in the current language. The root provides them once ([rememberFormatTexts])
 * so any screen can read them; the default only serves previews and fails loudly if nobody provided them.
 */
@Suppress("CompositionLocalAllowlist")
val LocalFormatTexts = staticCompositionLocalOf<FormatTexts> { error("FormatTexts not provided") }

/** Builds the [FormatTexts] of the current language for the composition (the root calls it once). */
@Composable
fun rememberFormatTexts(): FormatTexts {
    val strings = REQUIRED.strings.associateWith { stringResource(it) }
    val arrays = REQUIRED.arrays.associateWith { stringArrayResource(it) }
    return remember(strings, arrays) { buildFormatTexts({ strings.getValue(it) }, { arrays.getValue(it) }) }
}

/** The same texts for code that runs outside Compose (the alert notification, the widget). */
suspend fun loadFormatTexts(): FormatTexts {
    val strings = REQUIRED.strings.associateWith { getString(it) }
    val arrays = REQUIRED.arrays.associateWith { getStringArray(it) }
    return buildFormatTexts({ strings.getValue(it) }, { arrays.getValue(it) })
}

private class Required(val strings: List<StringResource>, val arrays: List<StringArrayResource>)

/** Every resource [buildFormatTexts] asks for, found by running it once with a lambda that only takes note. */
private val REQUIRED: Required by lazy {
    val strings = mutableListOf<StringResource>()
    val arrays = mutableListOf<StringArrayResource>()
    buildFormatTexts({ strings += it; "" }, { arrays += it; emptyList() })
    Required(strings.distinct(), arrays.distinct())
}

private fun buildFormatTexts(string: (StringResource) -> String, array: (StringArrayResource) -> List<String>) =
    FormatTexts(
        daysShort = array(Res.array.weekday_names_short),
        daysLong = array(Res.array.weekday_names),
        scheduleOpen24h = string(Res.string.fmt_schedule_open_24h),
        scheduleMissing = string(Res.string.fmt_schedule_missing),
        hours24 = string(Res.string.fmt_hours_24),
        open24h = string(Res.string.fmt_open_24h),
        opensUntilMidnight = string(Res.string.fmt_opens_until_midnight),
        closesAtPrefix = string(Res.string.fmt_closes_at),
        closedOpensPrefix = string(Res.string.fmt_closed_opens),
        onDayPrefix = string(Res.string.fmt_on_day),
        atPrefix = string(Res.string.fmt_at),
        shortClosesPrefix = string(Res.string.fmt_short_closes),
        shortOpensPrefix = string(Res.string.fmt_short_opens),
        stationsNone = string(Res.string.fmt_stations_none),
        stationOne = string(Res.string.fmt_station_one),
        stationsMany = string(Res.string.fmt_stations_many),
        scopeNear = string(Res.string.fmt_scope_near),
        scopeArea = string(Res.string.fmt_scope_area),
        scopeCountry = string(Res.string.fmt_scope_country),
        fuelLabels = FuelType.entries.associateWith { string(fuelLabelResource(it)) },
        gasolinePhrase = string(Res.string.fmt_gasoline_phrase),
        dieselPhrase = string(Res.string.fmt_diesel_phrase),
        sortLabels = SortOrder.entries.associateWith { string(sortLabelResource(it)) },
        defaultProfileName = string(Res.string.fmt_default_profile_name),
        defaultFavoriteName = string(Res.string.station_generic_name)
    )

private fun sortLabelResource(order: SortOrder) = when (order) {
    SortOrder.BEST -> Res.string.sort_best
    SortOrder.PRICE -> Res.string.sort_price
    SortOrder.DISTANCE -> Res.string.sort_distance
}

/** Exhaustive on purpose: a new fuel does not compile until it has a text. */
@Suppress("CyclomaticComplexMethod")
private fun fuelLabelResource(fuel: FuelType) = when (fuel) {
    FuelType.GASOLINE_95_E5 -> Res.string.fuel_gasoline_95_e5
    FuelType.GASOLINE_95_E10 -> Res.string.fuel_gasoline_95_e10
    FuelType.GASOLINE_95_E5_PREMIUM -> Res.string.fuel_gasoline_95_e5_premium
    FuelType.GASOLINE_95_E25 -> Res.string.fuel_gasoline_95_e25
    FuelType.GASOLINE_95_E85 -> Res.string.fuel_gasoline_95_e85
    FuelType.GASOLINE_98_E5 -> Res.string.fuel_gasoline_98_e5
    FuelType.GASOLINE_98_E10 -> Res.string.fuel_gasoline_98_e10
    FuelType.RENEWABLE_GASOLINE -> Res.string.fuel_renewable_gasoline
    FuelType.DIESEL_A -> Res.string.fuel_diesel_a
    FuelType.DIESEL_PREMIUM -> Res.string.fuel_diesel_premium
    FuelType.DIESEL_B -> Res.string.fuel_diesel_b
    FuelType.RENEWABLE_DIESEL -> Res.string.fuel_renewable_diesel
    FuelType.BIODIESEL -> Res.string.fuel_biodiesel
    FuelType.LPG -> Res.string.fuel_lpg
    FuelType.CNG -> Res.string.fuel_cng
    FuelType.LNG -> Res.string.fuel_lng
    FuelType.BIOGAS_CNG -> Res.string.fuel_biogas_cng
    FuelType.BIOGAS_LNG -> Res.string.fuel_biogas_lng
    FuelType.BIOETHANOL -> Res.string.fuel_bioethanol
    FuelType.HYDROGEN -> Res.string.fuel_hydrogen
    FuelType.METHANOL -> Res.string.fuel_methanol
    FuelType.AMMONIA -> Res.string.fuel_ammonia
    FuelType.ADBLUE -> Res.string.fuel_adblue
}
