package com.example.gasolineras.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.gasolineras.BuildConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Consentimiento (UMP, obligatorio en el EEE) y ciclo de vida de AdMob. Hasta que el usuario
 * responde al formulario (o ya respondio en otra sesion) no se inicializa AdMob ni se piden anuncios.
 */
object Anuncios {
    private val _listos = MutableStateFlow(false)
    val listos: StateFlow<Boolean> = _listos.asStateFlow()

    private val _privacidadRequerida = MutableStateFlow(false)
    val privacidadRequerida: StateFlow<Boolean> = _privacidadRequerida.asStateFlow()

    private const val TAG = "Anuncios"

    private var inicializando = false

    /** Nativos ya cargados por hueco de la lista: se reutilizan durante la sesion. */
    private val nativos = mutableMapOf<Int, NativeAd>()
    private val pendientes = mutableMapOf<Int, MutableList<(NativeAd) -> Unit>>()

    fun iniciar(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Formulario de consentimiento: ${error.errorCode} ${error.message}")
                    actualizar(activity, info)
                }
            },
            { error ->
                // Sin formulario RGPD publicado en AdMob (o sin red) no hay consentimiento ni anuncios en el EEE.
                Log.w(TAG, "Consentimiento no disponible: ${error.errorCode} ${error.message}")
                actualizar(activity, info)
            }
        )
        // Con consentimiento de una sesion anterior se puede empezar sin esperar a la red.
        actualizar(activity, info)
    }

    fun mostrarPrivacidad(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            actualizar(activity, UserMessagingPlatform.getConsentInformation(activity))
        }
    }

    private fun actualizar(activity: Activity, info: ConsentInformation) {
        _privacidadRequerida.value =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        Log.i(TAG, "Consentimiento: estado=${info.consentStatus} puedePedirAnuncios=${info.canRequestAds()}")
        if (!info.canRequestAds() || inicializando) return
        inicializando = true
        val app = activity.applicationContext
        // Google recomienda inicializar fuera del hilo principal.
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(app) { _listos.value = true }
        }
    }

    internal fun nativoGuardado(hueco: Int): NativeAd? = nativos[hueco]

    internal fun cargarNativo(context: Context, hueco: Int, alCargar: (NativeAd) -> Unit) {
        nativos[hueco]?.let {
            alCargar(it)
            return
        }
        val esperando = pendientes[hueco]
        if (esperando != null) {
            esperando += alCargar
            return
        }
        pendientes[hueco] = mutableListOf(alCargar)
        AdLoader.Builder(context, BuildConfig.ADMOB_NATIVO)
            .forNativeAd { ad ->
                nativos.put(hueco, ad)?.destroy()
                pendientes.remove(hueco)?.forEach { it(ad) }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Nativo sin anuncio: ${error.code} ${error.message}")
                    pendientes.remove(hueco)
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build()
            )
            .build()
            .loadAd(AdRequest.Builder().build())
    }

    /** Al cerrar la Activity: los nativos retienen vistas y memoria. */
    fun liberar() {
        nativos.values.forEach { it.destroy() }
        nativos.clear()
        pendientes.clear()
    }
}

private fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}

@Composable
actual fun rememberPrivacidadAnuncios(): (() -> Unit)? {
    val requerida by Anuncios.privacidadRequerida.collectAsState()
    val activity = LocalContext.current.actividad()
    return if (requerida && activity != null) {
        remember(activity) { { Anuncios.mostrarPrivacidad(activity) } }
    } else {
        null
    }
}

@Composable
actual fun anunciosDisponibles(): Boolean = Anuncios.listos.collectAsState().value

// ------------------------------------------------------------------ banner

@Composable
actual fun AnuncioBanner(modifier: Modifier) {
    val listos by Anuncios.listos.collectAsState()
    if (!listos) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val ancho = maxWidth.value.toInt()
        val context = LocalContext.current
        var cargado by remember(ancho) { mutableStateOf(false) }
        val tamano = remember(ancho) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, ancho) }
        val vista = remember(ancho) {
            AdView(context).apply {
                adUnitId = BuildConfig.ADMOB_BANNER
                setAdSize(tamano)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        cargado = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(vista) { onDispose { vista.destroy() } }
        Column {
            AnimatedVisibility(visible = cargado, enter = fadeIn() + expandVertically()) {
                Text(
                    "Anuncio",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            // Sin alto hasta que hay anuncio: si no llega ninguno, no queda un hueco vacio.
            AndroidView(
                factory = { vista },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (cargado) tamano.height.dp else 0.dp)
            )
        }
    }
}

// ------------------------------------------------------------------ nativo

/** Colores del tema que la vista nativa (Views, no Compose) necesita. */
private data class ColoresNativo(
    val texto: Int,
    val secundario: Int,
    val etiquetaFondo: Int,
    val etiquetaTexto: Int,
    val accionFondo: Int,
    val accionTexto: Int
)

@Composable
actual fun AnuncioNativo(hueco: Int, modifier: Modifier) {
    val listos by Anuncios.listos.collectAsState()
    if (!listos) return
    val context = LocalContext.current
    var anuncio by remember(hueco) { mutableStateOf(Anuncios.nativoGuardado(hueco)) }
    LaunchedEffect(hueco) {
        if (anuncio == null) Anuncios.cargarNativo(context, hueco) { anuncio = it }
    }
    val ad = anuncio ?: return

    val esquema = MaterialTheme.colorScheme
    val colores = ColoresNativo(
        texto = esquema.onSurface.toArgb(),
        secundario = esquema.onSurfaceVariant.toArgb(),
        etiquetaFondo = esquema.tertiaryContainer.toArgb(),
        etiquetaTexto = esquema.onTertiaryContainer.toArgb(),
        accionFondo = esquema.primary.toArgb(),
        accionTexto = esquema.onPrimary.toArgb()
    )
    // Misma forma y fondo que las tarjetas de gasolinera, pero con la etiqueta "Anuncio" bien visible.
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = esquema.surfaceContainerLow)
    ) {
        AndroidView(
            factory = { ctx -> PlantillaNativa(ctx).vista },
            update = { (it.tag as PlantillaNativa).mostrar(ad, colores) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Plantilla compacta (sin imagen grande): icono, titulo, texto y boton, como una fila de la lista. */
private class PlantillaNativa(context: Context) {
    /** NativeAdView es final: la plantilla la envuelve y se guarda en su tag. */
    val vista = NativeAdView(context).also { it.tag = this }
    private val dp = context.resources.displayMetrics.density
    private val icono = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams((40 * dp).toInt(), (40 * dp).toInt()).apply {
            marginEnd = (12 * dp).toInt()
        }
        scaleType = ImageView.ScaleType.CENTER_CROP
        clipToOutline = true
        background = GradientDrawable().apply { cornerRadius = 10 * dp }
    }
    private val etiqueta = TextView(context).apply {
        text = "Anuncio"
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.DEFAULT_BOLD
        setPadding((6 * dp).toInt(), (1 * dp).toInt(), (6 * dp).toInt(), (1 * dp).toInt())
    }
    private val titulo = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = (6 * dp).toInt()
        }
    }
    private val cuerpo = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    private val accion = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        gravity = Gravity.CENTER
        setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = (12 * dp).toInt()
        }
    }

    init {
        val cabecera = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(etiqueta)
            addView(titulo)
        }
        val textos = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(cabecera)
            addView(cuerpo)
        }
        val fila = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // Hueco a la derecha arriba para el icono de AdChoices que pinta el SDK.
            setPadding((14 * dp).toInt(), (10 * dp).toInt(), (22 * dp).toInt(), (10 * dp).toInt())
            addView(icono)
            addView(textos)
            addView(accion)
        }
        vista.addView(fila)
        vista.headlineView = titulo
        vista.bodyView = cuerpo
        vista.iconView = icono
        vista.callToActionView = accion
    }

    fun mostrar(ad: NativeAd, c: ColoresNativo) {
        titulo.text = ad.headline
        titulo.setTextColor(c.texto)
        cuerpo.text = ad.body
        cuerpo.setTextColor(c.secundario)
        cuerpo.visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
        etiqueta.setTextColor(c.etiquetaTexto)
        etiqueta.background = GradientDrawable().apply {
            cornerRadius = 50 * dp
            setColor(c.etiquetaFondo)
        }
        val imagen = ad.icon?.drawable
        icono.setImageDrawable(imagen)
        icono.visibility = if (imagen == null) View.GONE else View.VISIBLE
        accion.text = ad.callToAction
        accion.setTextColor(c.accionTexto)
        accion.background = GradientDrawable().apply {
            cornerRadius = 50 * dp
            setColor(c.accionFondo)
        }
        accion.visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
        vista.setNativeAd(ad)
    }
}
