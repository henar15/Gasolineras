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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.features.explore.ui.ExploreEvent
import com.example.gasolineras.features.explore.ui.ExploreScreen
import com.example.gasolineras.features.explore.ui.ExploreViewModel
import com.example.gasolineras.features.explore.ui.StationDetailSlot
import com.example.gasolineras.features.explore.ui.Tool
import com.example.gasolineras.features.explore.ui.paneDetailId
import com.example.gasolineras.features.stationdetail.ui.DetailScreen
import com.example.gasolineras.features.stationdetail.ui.StationDetailScreen
import com.example.gasolineras.features.stationdetail.ui.StationDetailViewModel
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.explore_pick_station
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** What the Explore destination needs from the navigation root. */
internal class ExploreHost(
    val viewModel: ExploreViewModel,
    val onOpenSettings: () -> Unit,
    val onTool: (Tool) -> Unit,
    /** null = new car. */
    val onEditProfile: (String?) -> Unit,
    /** false on web (R5-D2): no map, the list fills the screen. */
    val showMap: Boolean
)

/** The detail of a station inside the Explore sheet; it keeps its own ViewModel per station. */
private val StationDetailInSheet: StationDetailSlot = { id, onBack, onStationClick, onUnavailable, modifier ->
    StationDetailScreen(
        viewModel = koinViewModel<StationDetailViewModel>(key = id) { parametersOf(id, null) },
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
 * @param detailInSheet true on a phone (the detail of the selected station goes in the sheet); false with two panes (it
 * goes in the right pane, see [TwoPanes]). The selection is the same in both: it lives in the ViewModel.
 */
@Composable
internal fun ExploreHost.ListPane(detailInSheet: Boolean) {
    ExploreScreen(
        viewModel = viewModel,
        detail = StationDetailInSheet,
        onOpenSettings = onOpenSettings,
        detailInSheet = detailInSheet,
        onTool = onTool,
        onEditProfile = onEditProfile,
        showMap = showMap
    )
}

/**
 * Wide screens: list on the left and the selected station's detail on the right. It keeps no selection of its own: it
 * paints the one in the ViewModel, the same one the phone layout paints in the sheet, so rotating keeps it.
 */
@Composable
internal fun ExploreHost.TwoPanes() {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Only a change of the pane's station recomposes this, not every change of the Explore state.
    val paneStationId by remember { derivedStateOf { state.selection.paneDetailId(detailInSheet = false) } }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(LIST_WEIGHT).fillMaxHeight()) {
            ListPane(detailInSheet = false)
        }
        VerticalDivider()
        Box(Modifier.weight(DETAIL_WEIGHT).fillMaxHeight()) {
            val id = paneStationId
            if (id == null) {
                NoStationSelected()
            } else {
                // key: every detail starts clean (highlighted fuel, scroll, history).
                key(id) {
                    DetailScreen(
                        viewModel = koinViewModel<StationDetailViewModel>(key = id) { parametersOf(id, null) },
                        stationId = id,
                        onBack = null,
                        onStationClick = { viewModel.onEvent(ExploreEvent.DetailOpened(it)) },
                        showMap = showMap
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
            stringResource(Res.string.explore_pick_station),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

private const val LIST_WEIGHT = 0.45f
private const val DETAIL_WEIGHT = 0.55f
