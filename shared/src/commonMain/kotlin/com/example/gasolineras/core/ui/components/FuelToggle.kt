package com.example.gasolineras.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.theme.Spacing

/**
 * A choice between a few fuels (a bifuel's LPG and its gasoline), each chip with the shape of its family, which morphs
 * when the choice changes. Stateless: [selectedItem] comes from outside.
 */
@Composable
internal fun FuelToggle(
    options: List<FuelType>,
    selectedItem: FuelType,
    onChange: (FuelType) -> Unit,
    modifier: Modifier = Modifier
) {
    val texts = LocalFormatTexts.current
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
        options.forEach { fuel ->
            FuelChip(
                text = texts.fuelLabel(fuel),
                selectedItem = fuel == selectedItem,
                overMap = false,
                followWhenMarked = false,
                family = fuel.family,
                onClick = { if (fuel != selectedItem) onChange(fuel) }
            )
        }
    }
}
