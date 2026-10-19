package com.example.gasolineras.features.lpg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.lpg.domain.LpgAnalysis
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.lpg_euros
import com.example.gasolineras.resources.lpg_verdict_label
import com.example.gasolineras.resources.lpg_verdict_savings
import com.example.gasolineras.resources.lpg_verdict_tie
import com.example.gasolineras.resources.lpg_verdict_tie_text
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PERCENT = 100

/** "Today you should use": the winner (or a tie) and how much it saves per 100 km. */
@Composable
fun LpgVerdict(analysis: LpgAnalysis.Ready, primaryName: String, lpgName: String, modifier: Modifier = Modifier) {
    val prices = LocalPriceColors.current
    val comparison = analysis.comparison
    val (background, text) = if (analysis.tie) {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        prices.cheapContainer to prices.onCheapContainer
    }
    Surface(modifier = modifier, color = background, contentColor = text, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.lpg_verdict_label), style = MaterialTheme.typography.labelLarge)
            Text(
                text = when {
                    analysis.tie -> stringResource(Res.string.lpg_verdict_tie)
                    analysis.lpgWins -> lpgName
                    else -> primaryName
                },
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = if (analysis.tie) {
                    stringResource(Res.string.lpg_verdict_tie_text)
                } else {
                    stringResource(
                        Res.string.lpg_verdict_savings,
                        stringResource(Res.string.lpg_euros, formatDecimal(abs(comparison.savings100), 2)),
                        (abs(comparison.relativeSavings) * PERCENT).roundToInt()
                    )
                },
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
