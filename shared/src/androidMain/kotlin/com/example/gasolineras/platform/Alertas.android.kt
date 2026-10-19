package com.example.gasolineras.platform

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
import com.example.gasolineras.data.local.CacheEstaciones
import com.example.gasolineras.data.local.FavoritasRepositorio
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.createHttpClient
import com.example.gasolineras.data.repository.Alcance
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.domain.model.Favorita
import com.example.gasolineras.ui.format.formatearPrecio
import com.example.gasolineras.ui.format.formatoTitulo
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

private const val TRABAJO = "alertas-precio"
private const val CANAL = "alertas-precio"

/** Cada cuanto se comprueba: los precios del Ministerio cambian como mucho unas pocas veces al dia. */
private const val HORAS_ENTRE_COMPROBACIONES = 6L

@Composable
actual fun rememberControlAlertas(): ControlAlertas {
    val context = LocalContext.current.applicationContext
    // Quien pidio el permiso, para avisarle con la respuesta (sobrevive a las recomposiciones).
    val pendiente = remember { mutableListOf<(Boolean) -> Unit>() }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        pendiente.forEach { it(concedido) }
        pendiente.clear()
    }
    return remember(context, lanzador) {
        object : ControlAlertas {
            override val disponible = true

            override fun programar(activas: Boolean) {
                val wm = WorkManager.getInstance(context)
                if (!activas) {
                    wm.cancelUniqueWork(TRABAJO)
                    return
                }
                val peticion = PeriodicWorkRequestBuilder<AlertasWorker>(HORAS_ENTRE_COMPROBACIONES, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
                // KEEP: volver a activar no reinicia el reloj de la comprobacion ya programada.
                wm.enqueueUniquePeriodicWork(TRABAJO, ExistingPeriodicWorkPolicy.KEEP, peticion)
            }

            override fun pedirPermiso(onResultado: (Boolean) -> Unit) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    onResultado(true)
                    return
                }
                pendiente += onResultado
                lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

/**
 * Descarga solo las provincias de las favoritas con umbral y avisa de las que han bajado de el.
 * Cada bajada se avisa una vez: [Favorita.avisada] se rearma cuando el precio vuelve a subir.
 */
class AlertasWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val favoritas = FavoritasRepositorio(applicationContext.filesDir.absolutePath)
        val conAviso = favoritas.items.value.filter { it.umbral != null }
        if (conAviso.isEmpty()) return Result.success()

        val cliente = createHttpClient()
        val listado = try {
            GasolineraRepository(
                api = GasolineraApi(cliente),
                cache = CacheEstaciones(
                    applicationContext.cacheDir.absolutePath,
                    ahoraMs = { Clock.System.now().toEpochMilliseconds() }
                )
            ).cargar(Alcance.Provincias(conAviso.map { it.idProvincia }.toSet()))
        } catch (_: Exception) {
            return Result.retry()
        } finally {
            cliente.close()
        }

        val porId = listado.gasolineras.associateBy { it.id }
        for (f in conAviso) {
            val precio = porId[f.id]?.precios?.get(f.combustible) ?: continue
            val umbral = f.umbral ?: continue
            when {
                precio <= umbral && !f.avisada -> {
                    notificar(f, precio)
                    favoritas.actualizar(f.copy(avisada = true))
                }
                precio > umbral && f.avisada -> favoritas.actualizar(f.copy(avisada = false))
            }
        }
        return Result.success()
    }

    private fun notificar(f: Favorita, precio: Double) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CANAL, "Bajadas de precio", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Aviso cuando una gasolinera favorita baja del precio que elegiste"
                }
            )
        }
        val abrir = context.packageManager.getLaunchIntentForPackage(context.packageName)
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
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(AndroidAppConfig.notifications.smallIconRes)
            .setContentTitle("${f.nombre}: ${formatearPrecio(precio)}")
            .setContentText(
                "${f.combustible.etiqueta} en ${f.localidad.formatoTitulo()} ha bajado de " + formatearPrecio(f.umbral!!)
            )
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(f.id.hashCode(), notificacion)
    }
}
