package dev.local.binpreview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.createBitmap

/** Draws one transparent strip shared by the widget's size variants. */
internal fun widgetIcons(context: Context, bins: List<BinType>): Bitmap {
    val density = context.resources.displayMetrics.density
    val shown = bins.take(6)
    // Render at 72dp for a crisp two-row widget, keeping the original 16:20 proportions.
    val binHeight = 72f * density
    val binWidth = binHeight * .8f
    val gap = binHeight * .15f
    val width = if (shown.isEmpty()) 1 else (shown.size * binWidth + (shown.size - 1) * gap).toInt().coerceAtLeast(1)
    val height = binHeight.toInt().coerceAtLeast(1)
    val bitmap = createBitmap(width, height)
    if (shown.isEmpty()) return bitmap

    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { style = Paint.Style.FILL }
    val wheel = 0xff243b38.toInt()
    shown.forEachIndexed { index, bin ->
        val left = index * (binWidth + gap)
        val body = when (bin) {
            BinType.FOOD -> 0xfff2a45e.toInt()
            BinType.RECYCLING -> 0xff65b9a3.toInt()
            BinType.PAPER -> 0xff79a9d2.toInt()
            BinType.REFUSE -> 0xff97a2a0.toInt()
            BinType.GARDEN -> 0xff9dbb69.toInt()
            BinType.OTHER -> 0xffb29bc8.toInt()
        }
        val x = left + binWidth * .17f
        val y = binHeight * .20f
        val bodyWidth = binWidth * .66f
        val bodyHeight = binHeight * .70f

        // Slightly tapered sides keep the tiny silhouette recognisable as a wheelie bin.
        paint.color = body
        val shape = Path().apply {
            moveTo(x + bodyWidth * .08f, y)
            lineTo(x + bodyWidth * .92f, y)
            lineTo(x + bodyWidth * .84f, y + bodyHeight)
            quadTo(x + bodyWidth * .5f, y + bodyHeight * 1.04f, x + bodyWidth * .16f, y + bodyHeight)
            close()
        }
        canvas.drawPath(shape, paint)

        // Lid and its little grab handle sit just above the bin body.
        paint.color = shade(body, .82f)
        canvas.drawRoundRect(RectF(x - binWidth * .02f, y - binHeight * .10f, x + bodyWidth + binWidth * .02f, y + binHeight * .03f), binWidth * .08f, binWidth * .08f, paint)
        paint.color = body
        canvas.drawRoundRect(RectF(x + bodyWidth * .39f, y - binHeight * .16f, x + bodyWidth * .68f, y - binHeight * .09f), binWidth * .035f, binWidth * .035f, paint)

        paint.color = 0xb3ffffff.toInt()
        paint.strokeWidth = (binWidth * .055f).coerceAtLeast(1f)
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(x + bodyWidth * .26f, y + bodyHeight * .14f, x + bodyWidth * .26f, y + bodyHeight * .78f, paint)

        paint.color = wheel
        val radius = binWidth * .075f
        canvas.drawCircle(x + bodyWidth * .28f, binHeight * .94f, radius, paint)
        canvas.drawCircle(x + bodyWidth * .74f, binHeight * .94f, radius, paint)
    }
    return bitmap
}

private fun shade(color: Int, factor: Float): Int =
    (android.graphics.Color.alpha(color) shl 24) or
        ((android.graphics.Color.red(color) * factor).toInt() shl 16) or
        ((android.graphics.Color.green(color) * factor).toInt() shl 8) or
        (android.graphics.Color.blue(color) * factor).toInt()
