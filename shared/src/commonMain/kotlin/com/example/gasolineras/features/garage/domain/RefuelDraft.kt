package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.utils.deduceLiters
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.toDecimalText

/** Fuels a car can be refueled with: LPG and its base fuel for a bifuel car, the primary fuels otherwise. */
fun refuelFuelOptions(vehicle: Vehicle): List<FuelType> =
    if (vehicle.bifuelLpg) listOf(FuelType.LPG, vehicle.baseFuel) else FuelType.entries.filter { it.primary }

/** The fuel and price of the latest refuel are the best guess for the next one. */
fun newRefuelDraft(options: List<FuelType>, last: Refuel?): RefuelDraft = RefuelDraft(
    fuel = last?.fuel?.takeIf { it in options } ?: options.first(),
    priceText = last?.let { formatDecimal(it.pricePerLiter, PRICE_DECIMALS) }.orEmpty()
)

/**
 * The refuel form as the user types it. Amount, price and liters are tied together: the one that is not being
 * edited follows the others, so the user only has to type two of them.
 */
data class RefuelDraft(
    val fuel: FuelType,
    val priceText: String = "",
    val amountText: String = "",
    val litersText: String = "",
    val odometerText: String = "",
    val full: Boolean = true
) {
    private val price: Double? get() = priceText.toDecimalText()?.takeIf { it > 0 }
    private val liters: Double? get() = litersText.toDecimalText()?.takeIf { it > 0 }
    private val odometerKm: Int? get() = odometerText.trim().toIntOrNull()

    val isValid: Boolean get() = liters != null && price != null && (odometerText.isBlank() || odometerKm != null)

    fun withFuel(fuel: FuelType): RefuelDraft = copy(fuel = fuel)

    fun withFullTank(full: Boolean): RefuelDraft = copy(full = full)

    fun withOdometer(text: String): RefuelDraft = copy(odometerText = text.filter(Char::isDigit))

    fun withAmount(text: String): RefuelDraft = copy(amountText = text).litersFromAmount()

    fun withLiters(text: String): RefuelDraft = copy(litersText = text).amountFromLiters()

    fun withPrice(text: String): RefuelDraft {
        val updated = copy(priceText = text)
        return when {
            updated.amountText.isNotBlank() -> updated.litersFromAmount()
            updated.litersText.isNotBlank() -> updated.amountFromLiters()
            else -> updated
        }
    }

    /** null while the draft is not valid. */
    fun toRefuel(id: String, dateMs: Long): Refuel? {
        val liters = liters
        val price = price
        return if (liters != null && price != null && isValid) {
            Refuel(id, dateMs, fuel, liters, price, odometerKm, full)
        } else {
            null
        }
    }

    private fun litersFromAmount(): RefuelDraft {
        val amount = amountText.toDecimalText()?.takeIf { it > 0 }
        val price = price
        if (amount == null || price == null) return this
        return copy(litersText = formatDecimal(deduceLiters(amount, price), 2))
    }

    private fun amountFromLiters(): RefuelDraft {
        val liters = liters
        val price = price
        if (liters == null || price == null) return this
        return copy(amountText = formatDecimal(liters * price, 2))
    }
}

private const val PRICE_DECIMALS = 3
