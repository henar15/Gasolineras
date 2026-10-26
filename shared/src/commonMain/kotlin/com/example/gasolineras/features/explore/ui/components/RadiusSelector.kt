package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.RADII_KM
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.filters_all
import org.jetbrains.compose.resources.stringResource

/** The maximum distance, one choice among [RADII_KM] (null = all Spain), as a connected button group. */
@Composable
internal fun RadiusSelector(
    selected: Int?,
    enabled: Boolean,
    onChange: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    // Connected button group (M3 Expressive): a single choice among few options.
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        RADII_KM.forEachIndexed { i, radius ->
            ToggleButton(
                checked = radius == selected,
                onCheckedChange = { onChange(radius) },
                enabled = enabled,
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    RADII_KM.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    if (radius == null) stringResource(Res.string.filters_all) else "$radius",
                    maxLines = 1
                )
            }
        }
    }
}
