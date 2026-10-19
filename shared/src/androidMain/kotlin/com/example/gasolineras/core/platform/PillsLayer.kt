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
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay

/** Logo circle side, logo-price separation, horizontal padding, height, radius and tip (dp). */
private const val LOGO_DP = 16f
private const val GAP_DP = 6f
private const val PADDING_DP = 8f
private const val HEIGHT_DP = 24f
private const val TIP_DP = 5f
private const val MAX_PILLS = 120
private const val SELECTION_SCALE = 1.2f
/** Growth of the selected one: short, with a slight bounce (spatial). */
private const val SELECTION_DURATION_MS = 220L

/**
 * Side in px of the circular bitmap of an official logo: at the scale of the selected one so it does not pixelate.
 */
internal fun logoSidePx(dp: Float): Int = (LOGO_DP * dp * SELECTION_SCALE).toInt().coerceAtLeast(1)

/**
 * Reads the official PNGs of the [brands] that have one (CMP resources) and leaves them cropped in a circle over
 * their background color. Those already in [cache] are not read again; the result is added to [cache] and returned.
 * Brands without an official logo do not appear: they go through the vector.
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
        val bytes = runSuspendCatching { Res.readBytes(file) }.getOrNull() ?: continue
        val png = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
        cache[brand] = circular(png, logo.background.toInt(), side, dp)
        png.recycle()
    }
    HashMap(cache)
}

/** The [png] inside a circle of [background]; slightly inset so the border does not bite the symbol. */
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
    // 1 dp once scaled to the real side of the pin (the bitmap is made at the scale of the selected one).
    borderIfLight(c, r, background, side / LOGO_DP)
    return bmp
}

/** Light background: a thin gray border so the circle is not lost over light pills. */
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
 * Circular bitmap of each brand logo, cached (nulls too): the official one already resolved in [officials] or, if the
 * brand does not have it, its vector approximation (24×24) painted at [sidePx].
 */
internal class LogoCache(private val sidePx: Int, private val dp: Float, private val officials: Map<String, Bitmap>) {
    private val cache = HashMap<String, Bitmap?>()

    fun forBrand(brand: String): Bitmap? {
        if (brand.isEmpty()) return null
        officials[brand]?.let { return it }
        // getOrPut treats null as absent: with containsKey the brands without a logo are not recomputed either.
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

/** Relative luminance (WCAG) of an ARGB color, without depending on Color.luminance (API 26). */
internal fun luminanceOf(color: Int): Double {
    fun channel(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(Color.red(color)) + 0.7152 * channel(Color.green(color)) + 0.0722 * channel(Color.blue(color))
}

/**
 * From [LABELS_ZOOM] it draws one pill per visible station: background in the color of its level, logo on the left,
 * bold price and a tip that points at the coordinate. They are walked from cheapest to most expensive and the one
 * that would overlap an already drawn one is skipped (its point in the base layer stays underneath). The selected one
 * goes last, bigger and with a shadow, even if it collides.
 */
internal class PillLayer(
    private val points: List<MapPoint>,
    levelPaints: Map<PriceLevel, Paint>,
    textColor: Int,
    private val dp: Float,
    officialLogos: Map<String, Bitmap>,
    private val onTap: (String) -> Unit
) : Overlay() {

    /** Selected pill; assign it with [select] so it grows animated. */
    var selectedItem: String? = null
        private set

    /** Progress 0..1 of the selected one towards [SELECTION_SCALE]. */
    private var selectionProgress = 1f
    /** The previous one, going back to 1.0× while [previousProgress] drops to 0. */
    private var previousValue: String? = null
    private var previousProgress = 0f
    private var enterAnimation: ValueAnimator? = null
    private var exitAnimation: ValueAnimator? = null

    /**
     * The selection changes: the new one grows from 1.0× to 1.2× and the previous one goes back along the inverse
     * path from wherever it was (interruptible). With system animations disabled it jumps to the final state.
     * [animate] = false for the initial value when creating the layer.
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
        // If the new one is the one that was going back, it continues from its current scale.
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

    /** Indices of [points] sorted by price: computed once, not on every frame. */
    private val sortOrder: IntArray = points.indices.sortedBy { points[it].price }.toIntArray()
    private val geo = points.map { GeoPoint(it.lat, it.lon) }

    private val backgroundColor = levelPaints.mapValues { it.value.color }
    // Among white, near black and the theme text, the one with the most contrast (WCAG) against each background.
    private val textColor = backgroundColor.mapValues { (_, c) ->
        val l = luminanceOf(c)
        listOf(Color.WHITE, 0xFF1B1B1B.toInt(), textColor).maxBy { t ->
            val lt = luminanceOf(t)
            (maxOf(l, lt) + 0.05) / (minOf(l, lt) + 0.05)
        }
    }

    private val logos = LogoCache((LOGO_DP * dp).toInt().coerceAtLeast(1), dp, officialLogos)

    // Reserved so no objects are created in draw.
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

    /** Pills drawn in the last frame (in paint order) and their id, for touches. */
    private val drawn = ArrayList<RectF>(MAX_PILLS + 1)
    private val ids = ArrayList<String>(MAX_PILLS + 1)
    /** RectF pool to avoid allocating on every frame. */
    private val pool = ArrayList<RectF>(MAX_PILLS + 1)

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow) return
        // Without pills (far zoom) no old rects are left stealing touches either.
        drawn.clear()
        ids.clear()
        if (mapView.zoomLevelDouble < LABELS_ZOOM) return
        val projection = mapView.projection
        val box = mapView.boundingBox

        // The selected one reserves its slot first (the others avoid it) and is painted last. It is measured at 1.0×
        // and scaled around the tip: it grows upwards.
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
        // The previous one, while going back to 1.0×, is also drawn scaled.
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
            // For touches, the rect as it is seen.
            scaleFrom(selectionRect, tipSelectionX, tipSelectionY, selectionScale, selectionRect)
            drawn.add(selectionRect)
            ids.add(points[selectedIndex].id)
        }
    }

    private val tmpRect = RectF()

    /** [r] scaled around ([cx], [cy]) in a temporary rect (do not keep). */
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

    /** Paints at 1.0× with the canvas scaled [e] around the tip ([cx], [cy]). */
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

    /** RectF from the pool at position [i] (0 = the selected one); it only grows the first time. */
    private fun nextRect(i: Int): RectF {
        while (pool.size <= i) pool.add(RectF())
        return pool[i]
    }

    /** Text width plus the logo (if any); the rect is the body, the tip stays underneath. */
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

    /** From top to bottom (the last one painted is on top); if it misses, the touch goes on to the points layer. */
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
