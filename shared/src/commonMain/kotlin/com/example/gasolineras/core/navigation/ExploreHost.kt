package com.example.gasolineras.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.features.explore.ui.ExploreScreen
import com.example.gasolineras.features.explore.ui.ExploreViewModel
import com.example.gasolineras.features.explore.ui.StationDetailSlot
import com.example.gasolineras.features.explore.ui.Tool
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
 * goes in the right pane, as a [Route.Detail] of the back stack). The selection is the same in both: it lives in the
 * ViewModel and the back stack follows it.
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

/** The detail pane while no station is selected (two panes). */
@Composable
internal fun NoStationSelected() {
    Column(
        Modifier.fillMaxSize().padding(Spacing.message),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.group, Alignment.CenterVertically)
    ) {
        Icon(AppIcons.Pump, contentDescription = null, modifier = Modifier.size(48.dp))
        Text(
            stringResource(Res.string.explore_pick_station),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

