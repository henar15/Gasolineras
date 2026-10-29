package com.example.gasolineras.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.gasolineras.core.ui.components.FamilyShape

/**
 * The price panel as a bitmap: Glance has no gradients and its corner radius needs API 31, so the rounded panel with
 * the family gradient (top to bottom) and its outline is painted here, the same on API 24 and 36.
 */
internal fun panelBitmap(
    widthPx: Int,
    heightPx: Int,
    radiusPx: Float,
    stops: List<Color>,
    outline: Color,
    strokePx: Float
): Bitmap {
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val inset = strokePx / 2
    val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        if (stops.size == 1) {
            color = stops.first().toArgb()
        } else {
            shader = LinearGradient(
                0f, 0f, 0f, heightPx.toFloat(),
                stops.map { it.toArgb() }.toIntArray(), null, Shader.TileMode.CLAMP
            )
        }
    }
    canvas.drawRoundRect(rect, radiusPx, radiusPx, fill)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        color = outline.toArgb()
    }
    canvas.drawRoundRect(rect, radiusPx, radiusPx, stroke)
    return bitmap
}

/**
 * The family's label shape (circle, square or diamond) as a bitmap, filled and outlined like the app's. Drawn with a
 * plain Path: the app's MaterialShapes are not available outside Compose.
 */
internal fun familyShapeBitmap(shape: FamilyShape, sizePx: Int, fill: Color, outline: Color, strokePx: Float): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val inset = strokePx / 2
    val max = sizePx - inset
    val path = Path().apply {
        when (shape) {
            FamilyShape.CIRCLE -> addOval(RectF(inset, inset, max, max), Path.Direction.CW)
            FamilyShape.SQUARE -> {
                val radius = sizePx * SQUARE_CORNER
                addRoundRect(RectF(inset, inset, max, max), radius, radius, Path.Direction.CW)
            }
            FamilyShape.DIAMOND -> {
                val middle = sizePx / 2f
                moveTo(middle, inset)
                lineTo(max, middle)
                lineTo(middle, max)
                lineTo(inset, middle)
                close()
            }
        }
    }
    canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill.toArgb() })
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeJoin = Paint.Join.ROUND
            color = outline.toArgb()
        }
    )
    return bitmap
}

/** Corner radius of the square, as a share of its side (MaterialShapes.Square is slightly rounded too). */
private const val SQUARE_CORNER = 0.18f
