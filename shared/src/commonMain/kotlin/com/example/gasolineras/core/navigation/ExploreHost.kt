package com.example.gasolineras.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.features.explore.ui.ExploreScreen
import com.example.gasolineras.features.explore.ui.ExploreViewModel
import com.example.gasolineras.features.explore.ui.StationDetailSlot
import com.example.gasolineras.features.explore.ui.Tool
import com.example.gasolineras.features.stationdetail.ui.DetailScreen
import com.example.gasolineras.features.stationdetail.ui.StationDetailScreen
import com.example.gasolineras.features.stationdetail.ui.StationDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** What the Explore destination needs from the navigation root. */
internal class ExploreHost(
    val viewModel: ExploreViewModel,
    val onOpenSettings: () -> Unit,
    val onTool: (Tool) -> Unit,
    /** null = new car. */
    val onEditProfile: (String?) -> Unit
)

/** The detail of a station inside the Explore sheet; it keeps its own ViewModel per station. */
private val StationDetailInSheet: StationDetailSlot = { id, onBack, onStationClick, onUnavailable, modifier ->
    StationDetailScreen(
        viewModel = koinViewModel<StationDetailViewModel>(key = id) { parametersOf(id) },
        onStationClick = onStationClick,
        modifier = modifier,
        onBack = onBack,
        showBackAction = true,
        onUnavailable = onUnavailable
    )
}

/**
 * The map with the list.
 *
 * @param onStationClick only used with [detailInSheet] = false (two panes); on mobile the detail goes in the sheet.
 */
@Composable
internal fun ExploreHost.ListPane(onStationClick: (String) -> Unit, detailInSheet: Boolean) {
    ExploreScreen(
        viewModel = viewModel,
        detail = StationDetailInSheet,
        onStationClick = onStationClick,
        onOpenSettings = onOpenSettings,
        detailInSheet = detailInSheet,
        onTool = onTool,
        onEditProfile = onEditProfile
    )
}

/** Wide screens: list on the left and the selected detail on the right. */
@Composable
internal fun ExploreHost.TwoPanes() {
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    // Same as in ExploreScreen: every profile really applied closes the detail in the right panel.
    val resets = viewModel.uiState.collectAsStateWithLifecycle().value.resetCount
    var resetHandled by rememberSaveable { mutableIntStateOf(resets) }
    LaunchedEffect(resets) {
        if (resets != resetHandled) {
            resetHandled = resets
            selection = null
        }
    }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(LIST_WEIGHT).fillMaxHeight()) {
            ListPane(onStationClick = { selection = it }, detailInSheet = false)
        }
        VerticalDivider()
        Box(Modifier.weight(DETAIL_WEIGHT).fillMaxHeight()) {
            val id = selection
            if (id == null) {
                NoStationSelected()
            } else {
                // key: every detail starts clean (highlighted fuel, scroll, history).
                key(id) {
                    DetailScreen(
                        viewModel = koinViewModel<StationDetailViewModel>(key = id) { parametersOf(id) },
                        stationId = id,
                        onBack = null,
                        onStationClick = { selection = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun NoStationSelected() {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Icon(AppIcons.Pump, contentDescription = null, modifier = Modifier.size(48.dp))
        Text(
            "Elige una gasolinera de la lista para ver su ficha.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

private const val LIST_WEIGHT = 0.45f
private const val DETAIL_WEIGHT = 0.55f
