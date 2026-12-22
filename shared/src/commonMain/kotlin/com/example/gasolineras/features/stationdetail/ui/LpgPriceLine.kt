package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.FuelFamilyShape
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.features.stationdetail.domain.LpgVersusBase
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.detail_lpg_versus_base
import org.jetbrains.compose.resources.stringResource

/** For a bifuel: "Here LPG costs 0.680 €/L less than Gasoline 95 E5 (−43 %)", under the price panel. */
@Composable
internal fun LpgPriceLine(versus: LpgVersusBase, modifier: Modifier = Modifier) {
    val texts = LocalFormatTexts.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item)
    ) {
        FuelFamilyShape(FuelType.LPG.family, 16.dp)
        Text(
            stringResource(
                Res.string.detail_lpg_versus_base,
                formatDecimal(versus.cheaperBy, THOUSANDTHS),
                FuelType.LPG.priceUnit.symbol,
                texts.fuelLabel(versus.base),
                versus.percent
            ),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
