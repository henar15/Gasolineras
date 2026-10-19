package com.example.gasolineras.core.platform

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
import com.example.gasolineras.core.theme.logoOf
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay

/** Lado del círculo del logo, separación logo-precio, relleno horizontal, alto, radio y piquito (dp). */
private const val LOGO_DP = 16f
private const val GAP_DP = 6f
private const val PADDING_DP = 8f
private const val HEIGHT_DP = 24f
private const val TIP_DP = 5f
private const val MAX_PILLS = 120
private const val SELECTION_SCALE = 1.2f
/** Crecimiento de la seleccionada: corto, con un rebote leve (spatial). */
private const val SELECTION_DURATION_MS = 220L

/** Lado en px del bitmap circular de un logo oficial: a la escala de la seleccionada para que no se pixele. */
internal fun logoSidePx(dp: Float): Int = (LOGO_DP * dp * SELECTION_SCALE).toInt().coerceAtLeast(1)

/**
 * Lee los PNG oficiales de las [marcas] que lo tengan (recursos de CMP) y los deja recortados en
 * círculo sobre su color de fondo. Las ya presentes en [cache] no se vuelven a leer; el resultado
 * se añade a [cache] y se devuelve. Las marcas sin logo oficial no aparecen: van por el vector.
 */
internal suspend fun loadPinLogos(
    brands: Set<String>,
    dp: Float,
    cache: MutableMap<String, Bitmap>
): Map<String, Bitmap> = withContext(Dispatchers.Default) {
    val side = logoSidePx(dp)
    for (brand in brands) {
        if (brand in cache) continue
        val logo = logoOf(brand) ?: continue
        val file = logo.file ?: continue
        val bytes = runCatching { Res.readBytes(file) }.getOrNull() ?: continue
        val png = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
        cache[brand] = circular(png, logo.background.toInt(), side, dp)
        png.recycle()
    }
    HashMap(cache)
}

/** El [png] dentro de un círculo de [fondo]; algo metido hacia dentro para que el borde no muerda el símbolo. */
private fun circular(png: Bitmap, background: Int, side: Int, dp: Float): Bitmap {
    val bmp = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val r = side / 2f
    c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = background })
    val circle = Path().apply { addCircle(r, r, r, Path.Direction.CW) }
    c.save()
    c.clipPath(circle)
    val inset = side * 0.06f
    c.drawBitmap(png, null, RectF(inset, inset, side - inset, side - inset), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    c.restore()
    // 1 dp una vez escalado al lado real del pin (el bitmap se hace a la escala de la seleccionada).
    borderIfLight(c, r, background, side / LOGO_DP)
    return bmp
}

/** Fondo claro: un borde gris fino para que el círculo no se pierda sobre píldoras claras. */
private fun borderIfLight(c: Canvas, r: Float, background: Int, strokeData: Float) {
    if (luminanceOf(background) > 0.85) {
        c.drawCircle(r, r, r - strokeData / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeData
            color = 0xFF9E9E9E.toInt()
        })
    }
}

/**
 * Bitmap circular del logo de cada marca, cacheado (también los null): el oficial ya resuelto en
 * [oficiales] o, si la marca no lo tiene, su aproximación vectorial (24×24) pintada en [ladoPx].
 */
internal class LogoCache(private val sidePx: Int, private val dp: Float, private val officials: Map<String, Bitmap>) {
    private val cache = HashMap<String, Bitmap?>()

    fun forBrand(brand: String): Bitmap? {
        if (brand.isEmpty()) return null
        officials[brand]?.let { return it }
        // getOrPut trata null como ausente: con containsKey las marcas sin logo tampoco se recalculan.
        if (cache.containsKey(brand)) return cache[brand]
        val bmp = create(brand)
        cache[brand] = bmp
        return bmp
    }

    private fun create(brand: String): Bitmap? {
        val logo = logoOf(brand) ?: return null
        if (logo.strokes.isEmpty()) return null
        val bmp = Bitmap.createBitmap(sidePx, sidePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = sidePx / 2f
        val background = logo.background.toInt()
        c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = background })
        val scaleFactor = sidePx / 24f * 0.76f
        c.save()
        c.translate(sidePx * 0.12f, sidePx * 0.12f)
        c.scale(scaleFactor, scaleFactor)
        val paintStyle = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        logo.strokes.forEach { t ->
            val path = PathParser().parsePathString(t.path).toPath().asAndroidPath()
            paintStyle.color = t.color.toInt()
            c.drawPath(path, paintStyle)
        }
        c.restore()
        borderIfLight(c, r, background, 1f * dp)
        return bmp
    }
}

/** Luminancia relativa (WCAG) de un color ARGB, sin depender de Color.luminance (API 26). */
internal fun luminanceOf(color: Int): Double {
    fun channel(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(Color.red(color)) + 0.7152 * channel(Color.green(color)) + 0.0722 * channel(Color.blue(color))
}

/**
 * A partir de [ZOOM_ETIQUETAS] dibuja una píldora por estación visible: fondo del color de su nivel,
 * logo a la izquierda, precio en negrita y un piquito cuya punta cae en la coordenada. Se recorren
 * de más barata a más cara y se omite la que se solaparía con una ya dibujada (su punto de la capa
 * base sigue debajo). La seleccionada va la última, más grande y con sombra, aunque colisione.
 */
internal class PillLayer(
    private val points: List<MapPoint>,
    levelPaints: Map<PriceLevel, Paint>,
    textColor: Int,
    private val dp: Float,
    officialLogos: Map<String, Bitmap>,
    private val onTap: (String) -> Unit
) : Overlay() {

    /** Píldora seleccionada; asígnala con [seleccionar] para que crezca animada. */
    var selectedItem: String? = null
        private set

    /** Progreso 0..1 de la seleccionada hacia [ESCALA_SELECCION]. */
    private var selectionProgress = 1f
    /** La anterior, de vuelta a 1,0× mientras [progresoAnt] baja a 0. */
    private var previousValue: String? = null
    private var previousProgress = 0f
    private var enterAnimation: ValueAnimator? = null
    private var exitAnimation: ValueAnimator? = null

    /**
     * Cambia la seleccionada: la nueva crece de 1,0× a 1,2× y la anterior vuelve por el camino
     * inverso desde donde estuviera (interrumpible). Con las animaciones del sistema desactivadas
     * salta al estado final. [animar] = false para el valor inicial al crear la capa.
     */
    fun select(id: String?, mapView: MapView, animate: Boolean = true) {
        if (id == selectedItem) return
        enterAnimation?.cancel()
        exitAnimation?.cancel()
        val previous = selectedItem
        val priorProgress = selectionProgress
        selectedItem = id
        if (!animate || !animationsEnabled(mapView)) {
            selectionProgress = 1f
            previousValue = null
            previousProgress = 0f
            mapView.invalidate()
            return
        }
        // Si la nueva es la que estaba volviendo, sigue desde su escala actual.
        val from = if (id != null && id == previousValue) previousProgress else 0f
        previousValue = previous
        previousProgress = if (previous != null) priorProgress else 0f
        selectionProgress = from
        if (previous != null) {
            exitAnimation = ValueAnimator.ofFloat(previousProgress, 0f).apply {
                duration = SELECTION_DURATION_MS
                interpolator = OvershootInterpolator(1.2f)
                addUpdateListener {
                    previousProgress = it.animatedValue as Float
                    mapView.invalidate()
                }
                start()
            }
        }
        if (id != null) {
            enterAnimation = ValueAnimator.ofFloat(from, 1f).apply {
                duration = SELECTION_DURATION_MS
                interpolator = OvershootInterpolator(1.2f)
                addUpdateListener {
                    selectionProgress = it.animatedValue as Float
                    mapView.invalidate()
                }
                start()
            }
        }
        mapView.invalidate()
    }

    private fun animationsEnabled(mapView: MapView): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(mapView.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }

    private fun scaleOf(progress: Float) = 1f + (SELECTION_SCALE - 1f) * progress

    override fun onDetach(mapView: MapView?) {
        enterAnimation?.cancel()
        exitAnimation?.cancel()
        enterAnimation = null
        exitAnimation = null
        super.onDetach(mapView)
    }

    /** Índices de [puntos] ordenados por precio: se calcula una vez, no en cada frame. */
    private val sortOrder: IntArray = points.indices.sortedBy { points[it].price }.toIntArray()
    private val geo = points.map { GeoPoint(it.lat, it.lon) }

    private val backgroundColor = levelPaints.mapValues { it.value.color }
    // Entre blanco, casi negro y el texto del tema, el que más contraste (WCAG) con cada fondo.
    private val textColor = backgroundColor.mapValues { (_, c) ->
        val l = luminanceOf(c)
        listOf(Color.WHITE, 0xFF1B1B1B.toInt(), textColor).maxBy { t ->
            val lt = luminanceOf(t)
            (maxOf(l, lt) + 0.05) / (minOf(l, lt) + 0.05)
        }
    }

    private val logos = LogoCache((LOGO_DP * dp).toInt().coerceAtLeast(1), dp, officialLogos)

    // Reservados para no crear objetos en draw.
    private val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val shadowBackground = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        setShadowLayer(4 * dp, 0f, 1.5f * dp, 0x66000000)
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12 * dp
        typeface = Typeface.DEFAULT_BOLD
    }
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pixel = Point()
    private val rect = RectF()
    private val logoRect = RectF()
    private val tip = Path()

    /** Píldoras dibujadas en el último frame (en orden de pintado) y su id, para el toque. */
    private val drawn = ArrayList<RectF>(MAX_PILLS + 1)
    private val ids = ArrayList<String>(MAX_PILLS + 1)
    /** Pool de RectF para no asignar en cada frame. */
    private val pool = ArrayList<RectF>(MAX_PILLS + 1)

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow) return
        // Sin píldoras (zoom lejano) tampoco quedan rects viejos que roben toques.
        drawn.clear()
        ids.clear()
        if (mapView.zoomLevelDouble < LABELS_ZOOM) return
        val projection = mapView.projection
        val box = mapView.boundingBox

        // La seleccionada reserva su hueco primero (las demás la esquivan) y se pinta al final.
        // Se mide a 1,0× y se escala alrededor de la punta del piquito: crece hacia arriba.
        var selectedIndex = -1
        val sel = selectedItem
        if (sel != null) {
            selectedIndex = points.indexOfFirst { it.id == sel }
        }
        val selectionScale = scaleOf(selectionProgress)
        var selectionRect: RectF? = null
        var tipSelectionX = 0f
        var tipSelectionY = 0f
        if (selectedIndex >= 0) {
            projection.toPixels(geo[selectedIndex], pixel)
            tipSelectionX = pixel.x.toFloat()
            tipSelectionY = pixel.y.toFloat()
            selectionRect = nextRect(0).also { measure(points[selectedIndex], pixel, 1f, it) }
        }
        // La anterior, mientras vuelve a 1,0×, también se dibuja escalada.
        val prev = previousValue.takeIf { previousProgress != 0f }
        val previousScale = scaleOf(previousProgress)
        val selectionSeen = selectionRect?.let { scaled(it, tipSelectionX, tipSelectionY, selectionScale) }

        var n = 0
        for (i in sortOrder) {
            if (n >= MAX_PILLS) break
            if (i == selectedIndex) continue
            val p = points[i]
            if (!box.contains(p.lat, p.lon)) continue
            projection.toPixels(geo[i], pixel)
            measure(p, pixel, 1f, rect)
            val scaleFactor = if (prev != null && p.id == prev) previousScale else 1f
            val px = pixel.x.toFloat()
            val py = pixel.y.toFloat()
            val saved = nextRect(drawn.size + 1)
            scaleFrom(rect, px, py, scaleFactor, saved)
            if (selectionSeen != null && RectF.intersects(saved, selectionSeen)) continue
            if (drawn.any { RectF.intersects(it, saved) }) continue
            paintScaled(canvas, p, rect, px, py, scaleFactor, if (scaleFactor != 1f) shadowBackground else background)
            drawn.add(saved)
            ids.add(p.id)
            n++
        }

        if (selectionRect != null) {
            paintScaled(canvas, points[selectedIndex], selectionRect, tipSelectionX, tipSelectionY, selectionScale, shadowBackground)
            // Para el toque, el rect tal como se ve.
            scaleFrom(selectionRect, tipSelectionX, tipSelectionY, selectionScale, selectionRect)
            drawn.add(selectionRect)
            ids.add(points[selectedIndex].id)
        }
    }

    private val tmpRect = RectF()

    /** [r] escalado alrededor de ([cx], [cy]) en un rect temporal (no guardar). */
    private fun scaled(r: RectF, cx: Float, cy: Float, e: Float): RectF {
        scaleFrom(r, cx, cy, e, tmpRect)
        return tmpRect
    }

    private fun scaleFrom(r: RectF, cx: Float, cy: Float, e: Float, out: RectF) {
        out.set(
            cx + (r.left - cx) * e,
            cy + (r.top - cy) * e,
            cx + (r.right - cx) * e,
            cy + (r.bottom - cy) * e
        )
    }

    /** Pinta a 1,0× con el lienzo escalado [e] alrededor de la punta ([cx], [cy]). */
    private fun paintScaled(canvas: Canvas, p: MapPoint, r: RectF, cx: Float, cy: Float, e: Float, paintStyle: Paint) {
        if (e == 1f) {
            paint(canvas, p, r, 1f, paintStyle)
            return
        }
        val saved = canvas.save()
        canvas.scale(e, e, cx, cy)
        paint(canvas, p, r, 1f, paintStyle)
        canvas.restoreToCount(saved)
    }

    /** RectF del pool en la posición [i] (0 = la seleccionada); crece solo la primera vez. */
    private fun nextRect(i: Int): RectF {
        while (pool.size <= i) pool.add(RectF())
        return pool[i]
    }

    /** Ancho del texto más el logo (si lo hay); el rect es el cuerpo, el piquito queda debajo. */
    private fun measure(p: MapPoint, position: Point, scaleFactor: Float, out: RectF) {
        text.textSize = 12 * dp * scaleFactor
        val withLogo = logos.forBrand(p.brand) != null
        val width = (if (withLogo) (LOGO_DP + GAP_DP) * dp * scaleFactor else 0f) +
            text.measureText(p.label) + 2 * PADDING_DP * dp * scaleFactor
        val height = HEIGHT_DP * dp * scaleFactor
        val lower = position.y - TIP_DP * dp * scaleFactor
        out.set(position.x - width / 2, lower - height, position.x + width / 2, lower)
    }

    private fun paint(canvas: Canvas, p: MapPoint, r: RectF, scaleFactor: Float, paintStyle: Paint) {
        paintStyle.color = backgroundColor[p.level] ?: Color.GRAY
        val radius = r.height() / 2
        canvas.drawRoundRect(r, radius, radius, paintStyle)
        val halfTip = TIP_DP * dp * scaleFactor
        tip.reset()
        tip.moveTo(r.centerX() - halfTip, r.bottom - 0.5f)
        tip.lineTo(r.centerX() + halfTip, r.bottom - 0.5f)
        tip.lineTo(r.centerX(), r.bottom + halfTip)
        tip.close()
        canvas.drawPath(tip, paintStyle)

        var x = r.left + PADDING_DP * dp * scaleFactor
        val logo = logos.forBrand(p.brand)
        if (logo != null) {
            val side = LOGO_DP * dp * scaleFactor
            val y = r.centerY() - side / 2
            logoRect.set(x, y, x + side, y + side)
            canvas.drawBitmap(logo, null, logoRect, logoPaint)
            x += side + GAP_DP * dp * scaleFactor
        }
        text.textSize = 12 * dp * scaleFactor
        text.color = textColor[p.level] ?: Color.WHITE
        val base = r.centerY() - (text.ascent() + text.descent()) / 2
        canvas.drawText(p.label, x, base, text)
    }

    /** De arriba abajo (la última pintada va encima); si no acierta, el toque sigue a la capa de puntos. */
    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
        for (i in drawn.indices.reversed()) {
            if (drawn[i].contains(e.x, e.y)) {
                onTap(ids[i])
                return true
            }
        }
        return false
    }
}
