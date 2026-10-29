package com.example.gasolineras.core.ui.components

import com.example.gasolineras.core.domain.FuelFamily

/** The shapes of the European fuel label on every nozzle (Directive 2014/94/EU). */
enum class FamilyShape { CIRCLE, SQUARE, DIAMOND }

/** The label shape of a family; [FuelFamily.OTHER] is not on the label and has none. */
val FuelFamily.shape: FamilyShape?
    get() = when (this) {
        FuelFamily.GASOLINE -> FamilyShape.CIRCLE
        FuelFamily.DIESEL -> FamilyShape.SQUARE
        FuelFamily.GAS -> FamilyShape.DIAMOND
        FuelFamily.OTHER -> null
    }
