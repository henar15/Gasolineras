package com.example.gasolineras.core.ui.components

import androidx.compose.runtime.Composable
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceUnit
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.distance_spoken_km
import com.example.gasolineras.resources.distance_spoken_meters
import com.example.gasolineras.resources.price_spoken
import com.example.gasolineras.resources.price_spoken_kg
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PRICE_DECIMALS = 3
private const val METERS_PER_KM = 1000

/** A price as TalkBack should say it: "1,659 euros por litro" or "1,892 euros por kilo". */
@Composable
fun spokenPrice(price: Double, fuel: FuelType): String {
    val text = when (fuel.priceUnit) {
        PriceUnit.PER_LITER -> Res.string.price_spoken
        PriceUnit.PER_KILOGRAM -> Res.string.price_spoken_kg
    }
    return stringResource(text, formatDecimal(price, PRICE_DECIMALS))
}

/** A distance as TalkBack should say it: "850 metros" / "3,4 kilómetros". */
@Composable
fun spokenDistance(km: Double): String =
    if (km < 1.0) {
        stringResource(Res.string.distance_spoken_meters, (km * METERS_PER_KM).roundToInt())
    } else {
        stringResource(Res.string.distance_spoken_km, formatDecimal(km, 1))
    }
