package com.example.gasolineras.core.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.fuel_row_other
import org.jetbrains.compose.resources.stringResource

/** Fuel selector: the primary fuels as chips and the rest in a menu behind "Others". */
@Composable
internal fun FuelRow(
    selectedItem: FuelType,
    onChange: (FuelType) -> Unit,
    overMap: Boolean = true,
    margin: Dp = 0.dp
) {
    val texts = LocalFormatTexts.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = margin)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FuelType.entries.filter { it.primary }.forEach { fuel ->
            FuelChip(
                text = texts.fuelLabel(fuel),
                selectedItem = fuel == selectedItem,
                overMap = overMap,
                family = fuel.family,
                // Repeating the chosen one changes nothing: neither reload nor haptic.
                onClick = { if (fuel != selectedItem) onChange(fuel) }
            )
        }
        Box {
            // "More" opens a menu, it does not select: it is announced as a dropdown.
            FuelChip(
                text = if (selectedItem.primary) {
                    stringResource(Res.string.fuel_row_other)
                } else {
                    texts.fuelLabel(selectedItem)
                },
                selectedItem = !selectedItem.primary,
                role = Role.DropdownList,
                overMap = overMap,
                family = selectedItem.family.takeUnless { selectedItem.primary },
                onClick = { menuOpen = true }
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                FuelType.entries.filter { !it.primary }.forEach { fuel ->
                    DropdownMenuItem(
                        text = { Text(texts.fuelLabel(fuel)) },
                        onClick = {
                            onChange(fuel)
                            menuOpen = false
                        }
                    )
                }
            }
        }
    }
}
