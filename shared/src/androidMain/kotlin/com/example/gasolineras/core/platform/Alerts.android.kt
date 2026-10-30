package com.example.gasolineras.core.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.ui.components.loadFormatTexts
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FavoritesRepository
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.alerts_channel_description
import com.example.gasolineras.resources.alerts_channel_name
import com.example.gasolineras.resources.alerts_notification_text
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private const val WORK = "price-alerts"
private const val CHANNEL = "price-alerts"

/** How often to check: the Ministry prices change at most a few times a day. */
private const val HOURS_BETWEEN_CHECKS = 6L

@Composable
actual fun rememberAlertsControl(): AlertsControl {
    val context = LocalContext.current.applicationContext
    // Who asked for the permission, to notify them with the answer (survives recompositions).
    val pending = remember { mutableListOf<(Boolean) -> Unit>() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pending.forEach { it(granted) }
        pending.clear()
    }
    return remember(context, launcher) {
        object : AlertsControl {
            override val available = true

            override fun scheduleWork(activeList: Boolean) {
                val wm = WorkManager.getInstance(context)
                if (!activeList) {
                    wm.cancelUniqueWork(WORK)
                    return
                }
                val request = PeriodicWorkRequestBuilder<AlertsWorker>(HOURS_BETWEEN_CHECKS, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
                // KEEP: enabling again does not restart the clock of the check already scheduled.
                wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
            }

            override fun requestPermission(onResult: (Boolean) -> Unit) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    onResult(true)
                    return
                }
                pending += onResult
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

/**
 * Downloads only the provinces of the favorites with a threshold and notifies about those that dropped below it. Each
 * drop is notified once: [Favorite.notified] is re-armed when the price goes up again.
 */
class AlertsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {

    private val favorites: FavoritesRepository by inject()
    private val repository: StationRepository by inject()

    override suspend fun doWork(): Result {
        val withNotice = favorites.items.first().filter { it.threshold != null }
        if (withNotice.isEmpty()) return Result.success()

        val listing = runSuspendCatching {
            repository.load(LoadArea.Provinces(withNotice.map { it.provinceId }.toSet()))
        }.getOrElse { return Result.retry() }

        val byId = listing.stations.associateBy { it.id }
        for (f in withNotice) {
            val price = byId[f.id]?.prices?.get(f.fuel) ?: continue
            val threshold = f.threshold ?: continue
            when {
                price <= threshold && !f.notified -> {
                    postNotification(f, price)
                    favorites.refresh(f.copy(notified = true))
                }
                price > threshold && f.notified -> favorites.refresh(f.copy(notified = false))
            }
        }
        return Result.success()
    }

    private suspend fun postNotification(f: Favorite, price: Double) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    getString(Res.string.alerts_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = getString(Res.string.alerts_channel_description) }
            )
        }
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.setAction(AppIntentActions.FAVORITES)
            ?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            ?.let { launch ->
                PendingIntent.getActivity(
                    context,
                    f.id.hashCode(),
                    launch,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
        val texts = loadFormatTexts()
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(AndroidAppConfig.notifications.smallIconRes)
            .setContentTitle("${texts.favoriteName(f.name)}: ${formatPrice(price, f.fuel)}")
            .setContentText(
                getString(
                    Res.string.alerts_notification_text,
                    texts.fuelLabel(f.fuel),
                    f.locality.titleFormat(),
                    formatPrice(f.threshold!!, f.fuel)
                )
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(f.id.hashCode(), notification)
    }
}
