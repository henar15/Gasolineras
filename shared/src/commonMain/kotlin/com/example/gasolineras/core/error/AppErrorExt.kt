package com.example.gasolineras.core.error

import androidx.compose.runtime.Composable
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.error_invalid_response
import com.example.gasolineras.resources.error_location_unavailable
import com.example.gasolineras.resources.error_network_unavailable
import com.example.gasolineras.resources.error_no_data
import com.example.gasolineras.resources.error_origin_unknown
import com.example.gasolineras.resources.error_route_not_found
import com.example.gasolineras.resources.error_server
import com.example.gasolineras.resources.error_storage
import com.example.gasolineras.resources.error_storage_other_tab
import com.example.gasolineras.resources.error_storage_read
import com.example.gasolineras.resources.error_unknown
import org.jetbrains.compose.resources.stringResource

/** The text the user sees for an error. Never shows the exception message. */
@Composable
fun AppError.asString(): String = when (this) {
    is AppError.NetworkUnavailable -> stringResource(Res.string.error_network_unavailable)
    is AppError.ServerError -> stringResource(Res.string.error_server, statusCode)
    is AppError.InvalidResponse -> stringResource(Res.string.error_invalid_response)
    is AppError.NoDataAvailable -> stringResource(Res.string.error_no_data)
    is AppError.LocationUnavailable -> stringResource(Res.string.error_location_unavailable)
    is AppError.OriginUnknown -> stringResource(Res.string.error_origin_unknown)
    is AppError.RouteNotFound -> stringResource(Res.string.error_route_not_found)
    is AppError.StorageFailure -> stringResource(Res.string.error_storage)
    is AppError.StorageReadFailure -> stringResource(Res.string.error_storage_read)
    is AppError.StorageInOtherTab -> stringResource(Res.string.error_storage_other_tab)
    is AppError.Unknown -> stringResource(Res.string.error_unknown)
}
