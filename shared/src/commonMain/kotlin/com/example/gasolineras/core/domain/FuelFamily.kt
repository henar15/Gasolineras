package com.example.gasolineras.core.domain

/** The group a fuel is shown with: it picks the color and, later, the shape of its chip and price panel. */
enum class FuelFamily { GASOLINE, DIESEL, GAS, OTHER }

/**
 * Family of a fuel. Exhaustive on purpose (no `else`): a new fuel must be given a family.
 *
 * ASSUMPTION: bioethanol goes with the gasolines; methanol, ammonia and AdBlue have no family of their own (OTHER). The
 * EN 16942 labels were not read (direction document, 12.3).
 */
val FuelType.family: FuelFamily
    get() = when (this) {
        FuelType.GASOLINE_95_E5,
        FuelType.GASOLINE_95_E10,
        FuelType.GASOLINE_95_E5_PREMIUM,
        FuelType.GASOLINE_95_E25,
        FuelType.GASOLINE_95_E85,
        FuelType.GASOLINE_98_E5,
        FuelType.GASOLINE_98_E10,
        FuelType.RENEWABLE_GASOLINE,
        FuelType.BIOETHANOL -> FuelFamily.GASOLINE

        FuelType.DIESEL_A,
        FuelType.DIESEL_PREMIUM,
        FuelType.DIESEL_B,
        FuelType.RENEWABLE_DIESEL,
        FuelType.BIODIESEL -> FuelFamily.DIESEL

        FuelType.LPG,
        FuelType.CNG,
        FuelType.LNG,
        FuelType.BIOGAS_CNG,
        FuelType.BIOGAS_LNG,
        FuelType.HYDROGEN -> FuelFamily.GAS

        FuelType.METHANOL,
        FuelType.AMMONIA,
        FuelType.ADBLUE -> FuelFamily.OTHER
    }
