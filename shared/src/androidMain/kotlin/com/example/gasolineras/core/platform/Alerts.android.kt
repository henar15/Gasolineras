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
import com.example.gasolineras.core.data.LoadArea
import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.data.StationRepository
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.favorites.data.FavoritesRepository
import com.example.gasolineras.features.favorites.domain.Favorite
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

private const val WORK = "alertas-precio"
private const val CHANNEL = "alertas-precio"

/** Cada cuanto se comprueba: los precios del Ministerio cambian como mucho unas pocas veces al dia. */
private const val HOURS_BETWEEN_CHECKS = 6L

@Composable
actual fun rememberAlertsControl(): AlertsControl {
    val context = LocalContext.current.applicationContext
    // Quien pidio el permiso, para avisarle con la respuesta (sobrevive a las recomposiciones).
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
                // KEEP: volver a activar no reinicia el reloj de la comprobacion ya programada.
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
 * Descarga solo las provincias de las favoritas con umbral y avisa de las que han bajado de el.
 * Cada bajada se avisa una vez: [Favorita.avisada] se rearma cuando el precio vuelve a subir.
 */
class AlertsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val favorites = FavoritesRepository(applicationContext.filesDir.absolutePath)
        val withNotice = favorites.items.value.filter { it.threshold != null }
        if (withNotice.isEmpty()) return Result.success()

        val httpClient = createHttpClient()
        val listing = try {
            StationRepository(
                api = StationApi(httpClient),
                cache = StationCache(
                    applicationContext.cacheDir.absolutePath,
                    nowMs = { Clock.System.now().toEpochMilliseconds() }
                )
            ).load(LoadArea.Provinces(withNotice.map { it.provinceId }.toSet()))
        } catch (_: Exception) {
            return Result.retry()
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
