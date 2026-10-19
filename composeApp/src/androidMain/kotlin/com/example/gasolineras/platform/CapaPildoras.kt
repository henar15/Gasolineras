package com.example.gasolineras.platform

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.provider.Settings
import android.view.MotionEvent
import android.view.animation.OvershootInterpolator
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.example.gasolineras.resources.Res
import com.example.gasolineras.ui.componentes.NivelPrecio
import com.example.gasolineras.ui.theme.logoDe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay

/** Lado del círculo del logo, separación logo-precio, relleno horizontal, alto, radio y piquito (dp). */
private const val LOGO_DP = 16f
private const val HUECO_DP = 6f
private const val RELLENO_DP = 8f
private const val ALTO_DP = 24f
private const val PIQUITO_DP = 5f
private const val MAX_PILDORAS = 120
private const val ESCALA_SELECCION = 1.2f
/** Crecimiento de la seleccionada: corto, con un rebote leve (spatial). */
private const val DURACION_SELECCION_MS = 220L

/** Lado en px del bitmap circular de un logo oficial: a la escala de la seleccionada para que no se pixele. */
internal fun ladoLogoPx(dp: Float): Int = (LOGO_DP * dp * ESCALA_SELECCION).toInt().coerceAtLeast(1)

/**
 * Lee los PNG oficiales de las [marcas] que lo tengan (recursos de CMP) y los deja recortados en
 * círculo sobre su color de fondo. Las ya presentes en [cache] no se vuelven a leer; el resultado
 * se añade a [cache] y se devuelve. Las marcas sin logo oficial no aparecen: van por el vector.
 */
internal suspend fun cargarLogosPines(
    marcas: Set<String>,
    dp: Float,
    cache: MutableMap<String, Bitmap>
): Map<String, Bitmap> = withContext(Dispatchers.Default) {
    val lado = ladoLogoPx(dp)
    for (marca in marcas) {
        if (marca in cache) continue
        val logo = logoDe(marca) ?: continue
        val archivo = logo.archivo ?: continue
        val bytes = runCatching { Res.readBytes(archivo) }.getOrNull() ?: continue
        val png = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
        cache[marca] = circular(png, logo.fondo.toInt(), lado, dp)
        png.recycle()
    }
    HashMap(cache)
}

/** El [png] dentro de un círculo de [fondo]; algo metido hacia dentro para que el borde no muerda el símbolo. */
private fun circular(png: Bitmap, fondo: Int, lado: Int, dp: Float): Bitmap {
    val bmp = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val r = lado / 2f
    c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fondo })
    val circulo = Path().apply { addCircle(r, r, r, Path.Direction.CW) }
    c.save()
    c.clipPath(circulo)
    val inset = lado * 0.06f
    c.drawBitmap(png, null, RectF(inset, inset, lado - inset, lado - inset), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    c.restore()
    // 1 dp una vez escalado al lado real del pin (el bitmap se hace a la escala de la seleccionada).
    bordeSiClaro(c, r, fondo, lado / LOGO_DP)
    return bmp
}

/** Fondo claro: un borde gris fino para que el círculo no se pierda sobre píldoras claras. */
private fun bordeSiClaro(c: Canvas, r: Float, fondo: Int, trazo: Float) {
    if (luminancia(fondo) > 0.85) {
        c.drawCircle(r, r, r - trazo / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = trazo
            color = 0xFF9E9E9E.toInt()
        })
    }
}

/**
 * Bitmap circular del logo de cada marca, cacheado (también los null): el oficial ya resuelto en
 * [oficiales] o, si la marca no lo tiene, su aproximación vectorial (24×24) pintada en [ladoPx].
 */
internal class CacheLogos(private val ladoPx: Int, private val dp: Float, private val oficiales: Map<String, Bitmap>) {
    private val cache = HashMap<String, Bitmap?>()

    fun de(marca: String): Bitmap? {
        if (marca.isEmpty()) return null
        oficiales[marca]?.let { return it }
        // getOrPut trata null como ausente: con containsKey las marcas sin logo tampoco se recalculan.
        if (cache.containsKey(marca)) return cache[marca]
        val bmp = crear(marca)
        cache[marca] = bmp
        return bmp
    }

    private fun crear(marca: String): Bitmap? {
        val logo = logoDe(marca) ?: return null
        if (logo.trazos.isEmpty()) return null
        val bmp = Bitmap.createBitmap(ladoPx, ladoPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = ladoPx / 2f
        val fondo = logo.fondo.toInt()
        c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fondo })
        val escala = ladoPx / 24f * 0.76f
        c.save()
        c.translate(ladoPx * 0.12f, ladoPx * 0.12f)
        c.scale(escala, escala)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        logo.trazos.forEach { t ->
            val path = PathParser().parsePathString(t.path).toPath().asAndroidPath()
            pintura.color = t.color.toInt()
            c.drawPath(path, pintura)
        }
        c.restore()
        bordeSiClaro(c, r, fondo, 1f * dp)
        return bmp
    }
}

/** Luminancia relativa (WCAG) de un color ARGB, sin depender de Color.luminance (API 26). */
internal fun luminancia(color: Int): Double {
    fun canal(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * canal(Color.red(color)) + 0.7152 * canal(Color.green(color)) + 0.0722 * canal(Color.blue(color))
}

/**
 * A partir de [ZOOM_ETIQUETAS] dibuja una píldora por estación visible: fondo del color de su nivel,
 * logo a la izquierda, precio en negrita y un piquito cuya punta cae en la coordenada. Se recorren
 * de más barata a más cara y se omite la que se solaparía con una ya dibujada (su punto de la capa
 * base sigue debajo). La seleccionada va la última, más grande y con sombra, aunque colisione.
 */
internal class CapaPildoras(
    private val puntos: List<PuntoMapa>,
    pinturasNivel: Map<NivelPrecio, Paint>,
    colorTexto: Int,
    private val dp: Float,
    logosOficiales: Map<String, Bitmap>,
    private val alClick: (String) -> Unit
) : Overlay() {

    /** Píldora seleccionada; asígnala con [seleccionar] para que crezca animada. */
    var seleccionado: String? = null
        private set

    /** Progreso 0..1 de la seleccionada hacia [ESCALA_SELECCION]. */
    private var progresoSel = 1f
    /** La anterior, de vuelta a 1,0× mientras [progresoAnt] baja a 0. */
    private var anterior: String? = null
    private var progresoAnt = 0f
    private var animEntrada: ValueAnimator? = null
    private var animSalida: ValueAnimator? = null

    /**
     * Cambia la seleccionada: la nueva crece de 1,0× a 1,2× y la anterior vuelve por el camino
     * inverso desde donde estuviera (interrumpible). Con las animaciones del sistema desactivadas
     * salta al estado final. [animar] = false para el valor inicial al crear la capa.
     */
    fun seleccionar(id: String?, mapView: MapView, animar: Boolean = true) {
        if (id == seleccionado) return
        animEntrada?.cancel()
        animSalida?.cancel()
        val previo = seleccionado
        val progresoPrevio = progresoSel
        seleccionado = id
        if (!animar || !animacionesActivas(mapView)) {
            progresoSel = 1f
            anterior = null
            progresoAnt = 0f
            mapView.invalidate()
            return
        }
        // Si la nueva es la que estaba volviendo, sigue desde su escala actual.
        val desde = if (id != null && id == anterior) progresoAnt else 0f
        anterior = previo
        progresoAnt = if (previo != null) progresoPrevio else 0f
        progresoSel = desde
        if (previo != null) {
            animSalida = ValueAnimator.ofFloat(progresoAnt, 0f).apply {
                duration = DURACION_SELECCION_MS
                interpolator = OvershootInterpolator(1.2f)
                addUpdateListener {
                    progresoAnt = it.animatedValue as Float
                    mapView.invalidate()
                }
                start()
            }
        }
        if (id != null) {
            animEntrada = ValueAnimator.ofFloat(desde, 1f).apply {
                duration = DURACION_SELECCION_MS
                interpolator = OvershootInterpolator(1.2f)
                addUpdateListener {
                    progresoSel = it.animatedValue as Float
                    mapView.invalidate()
                }
                start()
            }
        }
        mapView.invalidate()
    }

    private fun animacionesActivas(mapView: MapView): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(mapView.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }

    private fun escalaDe(progreso: Float) = 1f + (ESCALA_SELECCION - 1f) * progreso

    override fun onDetach(mapView: MapView?) {
        animEntrada?.cancel()
        animSalida?.cancel()
        animEntrada = null
        animSalida = null
        super.onDetach(mapView)
    }

    /** Índices de [puntos] ordenados por precio: se calcula una vez, no en cada frame. */
    private val orden: IntArray = puntos.indices.sortedBy { puntos[it].precio }.toIntArray()
    private val geo = puntos.map { GeoPoint(it.lat, it.lon) }

    private val colorFondo = pinturasNivel.mapValues { it.value.color }
    // Entre blanco, casi negro y el texto del tema, el que más contraste (WCAG) con cada fondo.
    private val colorTexto = colorFondo.mapValues { (_, c) ->
        val l = luminancia(c)
        listOf(Color.WHITE, 0xFF1B1B1B.toInt(), colorTexto).maxBy { t ->
            val lt = luminancia(t)
            (maxOf(l, lt) + 0.05) / (minOf(l, lt) + 0.05)
        }
    }

    private val logos = CacheLogos((LOGO_DP * dp).toInt().coerceAtLeast(1), dp, logosOficiales)

    // Reservados para no crear objetos en draw.
    private val fondo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val fondoSombra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        setShadowLayer(4 * dp, 0f, 1.5f * dp, 0x66000000)
    }
    private val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12 * dp
        typeface = Typeface.DEFAULT_BOLD
    }
    private val pinturaLogo = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pixel = Point()
    private val rect = RectF()
    private val rectLogo = RectF()
    private val piquito = Path()

    /** Píldoras dibujadas en el último frame (en orden de pintado) y su id, para el toque. */
    private val dibujadas = ArrayList<RectF>(MAX_PILDORAS + 1)
    private val ids = ArrayList<String>(MAX_PILDORAS + 1)
    /** Pool de RectF para no asignar en cada frame. */
    private val pool = ArrayList<RectF>(MAX_PILDORAS + 1)

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow) return
        // Sin píldoras (zoom lejano) tampoco quedan rects viejos que roben toques.
        dibujadas.clear()
        ids.clear()
        if (mapView.zoomLevelDouble < ZOOM_ETIQUETAS) return
        val proyeccion = mapView.projection
        val caja = mapView.boundingBox

        // La seleccionada reserva su hueco primero (las demás la esquivan) y se pinta al final.
        // Se mide a 1,0× y se escala alrededor de la punta del piquito: crece hacia arriba.
        var indiceSel = -1
        val sel = seleccionado
        if (sel != null) {
            indiceSel = puntos.indexOfFirst { it.id == sel }
        }
        val escalaSel = escalaDe(progresoSel)
        var rectSel: RectF? = null
        var puntaSelX = 0f
        var puntaSelY = 0f
        if (indiceSel >= 0) {
            proyeccion.toPixels(geo[indiceSel], pixel)
            puntaSelX = pixel.x.toFloat()
            puntaSelY = pixel.y.toFloat()
            rectSel = siguienteRect(0).also { medir(puntos[indiceSel], pixel, 1f, it) }
        }
        // La anterior, mientras vuelve a 1,0×, también se dibuja escalada.
        val ant = anterior.takeIf { progresoAnt != 0f }
        val escalaAnt = escalaDe(progresoAnt)
        val selVisto = rectSel?.let { escalado(it, puntaSelX, puntaSelY, escalaSel) }

        var n = 0
        for (i in orden) {
            if (n >= MAX_PILDORAS) break
            if (i == indiceSel) continue
            val p = puntos[i]
            if (!caja.contains(p.lat, p.lon)) continue
            proyeccion.toPixels(geo[i], pixel)
            medir(p, pixel, 1f, rect)
            val escala = if (ant != null && p.id == ant) escalaAnt else 1f
            val px = pixel.x.toFloat()
            val py = pixel.y.toFloat()
            val guardado = siguienteRect(dibujadas.size + 1)
            escalarDesde(rect, px, py, escala, guardado)
            if (selVisto != null && RectF.intersects(guardado, selVisto)) continue
            if (dibujadas.any { RectF.intersects(it, guardado) }) continue
            pintarEscalada(canvas, p, rect, px, py, escala, if (escala != 1f) fondoSombra else fondo)
            dibujadas.add(guardado)
            ids.add(p.id)
            n++
        }

        if (rectSel != null) {
            pintarEscalada(canvas, puntos[indiceSel], rectSel, puntaSelX, puntaSelY, escalaSel, fondoSombra)
            // Para el toque, el rect tal como se ve.
            escalarDesde(rectSel, puntaSelX, puntaSelY, escalaSel, rectSel)
            dibujadas.add(rectSel)
            ids.add(puntos[indiceSel].id)
        }
    }

    private val rectTmp = RectF()

    /** [r] escalado alrededor de ([cx], [cy]) en un rect temporal (no guardar). */
    private fun escalado(r: RectF, cx: Float, cy: Float, e: Float): RectF {
        escalarDesde(r, cx, cy, e, rectTmp)
        return rectTmp
    }

    private fun escalarDesde(r: RectF, cx: Float, cy: Float, e: Float, out: RectF) {
        out.set(
            cx + (r.left - cx) * e,
            cy + (r.top - cy) * e,
            cx + (r.right - cx) * e,
            cy + (r.bottom - cy) * e
        )
    }

    /** Pinta a 1,0× con el lienzo escalado [e] alrededor de la punta ([cx], [cy]). */
    private fun pintarEscalada(canvas: Canvas, p: PuntoMapa, r: RectF, cx: Float, cy: Float, e: Float, pintura: Paint) {
        if (e == 1f) {
            pintar(canvas, p, r, 1f, pintura)
            return
        }
        val guardado = canvas.save()
        canvas.scale(e, e, cx, cy)
        pintar(canvas, p, r, 1f, pintura)
        canvas.restoreToCount(guardado)
    }

    /** RectF del pool en la posición [i] (0 = la seleccionada); crece solo la primera vez. */
    private fun siguienteRect(i: Int): RectF {
        while (pool.size <= i) pool.add(RectF())
        return pool[i]
    }

    /** Ancho del texto más el logo (si lo hay); el rect es el cuerpo, el piquito queda debajo. */
    private fun medir(p: PuntoMapa, en: Point, escala: Float, out: RectF) {
        texto.textSize = 12 * dp * escala
        val conLogo = logos.de(p.marca) != null
        val ancho = (if (conLogo) (LOGO_DP + HUECO_DP) * dp * escala else 0f) +
            texto.measureText(p.etiqueta) + 2 * RELLENO_DP * dp * escala
        val alto = ALTO_DP * dp * escala
        val inferior = en.y - PIQUITO_DP * dp * escala
        out.set(en.x - ancho / 2, inferior - alto, en.x + ancho / 2, inferior)
    }

    private fun pintar(canvas: Canvas, p: PuntoMapa, r: RectF, escala: Float, pintura: Paint) {
        pintura.color = colorFondo[p.nivel] ?: Color.GRAY
        val radio = r.height() / 2
        canvas.drawRoundRect(r, radio, radio, pintura)
        val medioPiquito = PIQUITO_DP * dp * escala
        piquito.reset()
        piquito.moveTo(r.centerX() - medioPiquito, r.bottom - 0.5f)
        piquito.lineTo(r.centerX() + medioPiquito, r.bottom - 0.5f)
        piquito.lineTo(r.centerX(), r.bottom + medioPiquito)
        piquito.close()
        canvas.drawPath(piquito, pintura)

        var x = r.left + RELLENO_DP * dp * escala
        val logo = logos.de(p.marca)
        if (logo != null) {
            val lado = LOGO_DP * dp * escala
            val y = r.centerY() - lado / 2
            rectLogo.set(x, y, x + lado, y + lado)
            canvas.drawBitmap(logo, null, rectLogo, pinturaLogo)
            x += lado + HUECO_DP * dp * escala
        }
        texto.textSize = 12 * dp * escala
        texto.color = colorTexto[p.nivel] ?: Color.WHITE
        val base = r.centerY() - (texto.ascent() + texto.descent()) / 2
        canvas.drawText(p.etiqueta, x, base, texto)
    }

    /** De arriba abajo (la última pintada va encima); si no acierta, el toque sigue a la capa de puntos. */
    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
        for (i in dibujadas.indices.reversed()) {
            if (dibujadas[i].contains(e.x, e.y)) {
                alClick(ids[i])
                return true
            }
        }
        return false
    }
}
