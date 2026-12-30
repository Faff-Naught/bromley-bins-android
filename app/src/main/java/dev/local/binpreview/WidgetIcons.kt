package dev.local.binpreview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.DrawableRes
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

/** Shared by the Compose schedule, settings and home screen widget. */
@get:DrawableRes
internal val BinType.illustrationRes: Int
    get() = when (this) {
        BinType.FOOD -> R.drawable.bin_food
        BinType.RECYCLING -> R.drawable.bin_recycling
        BinType.PAPER -> R.drawable.bin_paper
        BinType.REFUSE -> R.drawable.bin_refuse
        BinType.GARDEN -> R.drawable.bin_garden
        BinType.OTHER -> R.drawable.bin_other
    }

/** Draws one transparent strip shared by the widget's size variants. */
internal fun widgetIcons(context: Context, bins: List<BinType>): Bitmap {
    val density = context.resources.displayMetrics.density
    val shown = bins.take(6)
    val height = (72f * density).roundToInt().coerceAtLeast(1)
    val binWidth = (height * .8f).roundToInt().coerceAtLeast(1)
    val gap = (height * .15f).roundToInt()
    val width = (shown.size * (binWidth + gap) - gap).coerceAtLeast(1)
    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    shown.forEachIndexed { index, bin ->
        val left = index * (binWidth + gap)
        val icon = requireNotNull(context.getDrawable(bin.illustrationRes))
        icon.setBounds(left, 0, left + binWidth, height)
        icon.draw(canvas)
    }
    return bitmap
}
