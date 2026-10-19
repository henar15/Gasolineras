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
import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.data.StationRepositoryImpl
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.favorites.data.FavoritesRepositoryImpl
import com.example.gasolineras.features.favorites.domain.Favorite
import com.example.gasolineras.features.favorites.domain.FavoritesRepository
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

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
class AlertsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val favorites = FavoritesRepositoryImpl(applicationContext.filesDir.absolutePath)
        val withNotice = favorites.items.value.filter { it.threshold != null }
        if (withNotice.isEmpty()) return Result.success()

        val httpClient = createHttpClient()
        val listing = try {
            runSuspendCatching {
                StationRepositoryImpl(
                api = StationApi(httpClient),
                cache = StationCache(
                    applicationContext.cacheDir.absolutePath,
                    nowMs = { Clock.System.now().toEpochMilliseconds() }
                )
                ).load(LoadArea.Provinces(withNotice.map { it.provinceId }.toSet()))
            }.getOrElse { return Result.retry() }
        } finally {
            httpClient.close()
        }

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

    private fun postNotification(f: Favorite, price: Double) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Bajadas de precio", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Aviso cuando una gasolinera favorita baja del precio que elegiste"
                }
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
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(AndroidAppConfig.notifications.smallIconRes)
            .setContentTitle("${f.name}: ${formatPrice(price)}")
            .setContentText(
                "${f.fuel.label} en ${f.locality.titleFormat()} ha bajado de " + formatPrice(f.threshold!!)
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(f.id.hashCode(), notification)
    }
}
