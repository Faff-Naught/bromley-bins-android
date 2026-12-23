package dev.local.binpreview

internal enum class WidgetSize { TILE, STRIP, COMPACT, FULL }

internal fun widgetSize(width: Int, height: Int): WidgetSize = when {
    width < 110 -> WidgetSize.TILE
    height < 76 -> WidgetSize.STRIP
    width >= 185 && height >= 105 -> WidgetSize.FULL
    else -> WidgetSize.COMPACT
}

// Older launchers report the bounds across both orientations rather than exact sizes.
internal fun widgetBounds(
    minWidth: Int, minHeight: Int, maxWidth: Int, maxHeight: Int, landscape: Boolean
): Pair<Int, Int> {
    fun dimension(first: Int, second: Int, fallback: Int) =
        first.takeIf { it > 0 } ?: second.takeIf { it > 0 } ?: fallback

    return if (landscape) {
        dimension(maxWidth, minWidth, 120) to dimension(minHeight, maxHeight, 50)
    } else {
        dimension(minWidth, maxWidth, 120) to dimension(maxHeight, minHeight, 50)
    }
}
