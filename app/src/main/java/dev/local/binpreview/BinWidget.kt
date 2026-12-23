package dev.local.binpreview

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.os.BundleCompat
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class BinWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it, manager.getAppWidgetOptions(it)) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        update(context, manager, id, newOptions)
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, BinWidget::class.java)).forEach {
                update(context, manager, it, manager.getAppWidgetOptions(it))
            }
        }

        private fun update(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
            val card = CollectionCard(context, id)
            if (Build.VERSION.SDK_INT >= 31) {
                val sizes = BundleCompat.getParcelableArrayList(
                    options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java
                ).orEmpty().filter { it.width > 0 && it.height > 0 }.distinct()
                // Android selects the matching view on rotation and on folding a device.
                if (sizes.size in 1..16) {
                    val layouts = sizes.associateWith { card.render(it.width.toInt(), it.height.toInt()) }
                    manager.updateAppWidget(id, RemoteViews(layouts))
                    return
                }
            }
            fun legacy(landscape: Boolean): RemoteViews {
                val (width, height) = widgetBounds(
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),
                    landscape
                )
                return card.render(width, height)
            }
            manager.updateAppWidget(id, RemoteViews(legacy(true), legacy(false)))
        }
    }
}

private val fullDate = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)
private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.UK)
private val numericDate = DateTimeFormatter.ofPattern("d/M", Locale.UK)
private val weekday = DateTimeFormatter.ofPattern("EEE", Locale.UK)

// Take a single local snapshot per instance. Resizing never contacts the network.
private class CollectionCard(private val context: Context, id: Int) {
    private val launch = PendingIntent.getActivity(
        context, id, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    private val prefs = binPrefs(context)
    private val sample = prefs.savedAddress() == null
    private val schedule = if (sample) null else liveSchedule(context)
    private val missing = !sample && schedule == null
    private val today = LocalDate.now(London)
    private val next = visibleSchedule(
        if (sample) DemoScheduleSource.load(today) else schedule?.days.orEmpty(),
        today, hiddenBins(context)
    ).firstOrNull()
    private val status = when {
        sample -> context.getString(R.string.widget_sample)
        schedule != null && (isOutdated(schedule, Instant.now()) || prefs.contains(FAILURE)) ->
            context.getString(R.string.widget_saved)
        else -> null
    }
    private val icons by lazy { next?.let { widgetIcons(context, it.bins) } }
    private val heading = context.getString(when {
        missing -> R.string.widget_unavailable_heading
        next == null -> R.string.widget_empty_heading
        else -> R.string.widget_next_collection
    })
    private val details = next?.bins?.joinToString(" · ") { it.label }
        ?: context.getString(if (missing) R.string.widget_unavailable else R.string.widget_empty_message)
    private val shortNames = next?.bins?.joinToString(" · ") { bin ->
        context.getString(when (bin) {
            BinType.FOOD -> R.string.widget_bin_food
            BinType.RECYCLING -> R.string.widget_bin_recycling
            BinType.PAPER -> R.string.widget_bin_paper
            BinType.REFUSE -> R.string.widget_bin_refuse
            BinType.GARDEN -> R.string.widget_bin_garden
            BinType.OTHER -> R.string.widget_bin_other
        })
    }

    fun render(width: Int, height: Int): RemoteViews {
        val size = widgetSize(width, height)
        val full = size == WidgetSize.FULL
        val views = RemoteViews(context.packageName, if (full) R.layout.widget_bin else R.layout.widget_small)
        views.setOnClickPendingIntent(R.id.widget_card, launch)
        views.setContentDescription(R.id.widget_card,
            listOfNotNull(status, heading, next?.date?.format(fullDate), details).joinToString(". "))
        if (full) {
            views.setTextViewText(R.id.widget_heading, heading)
            views.show(R.id.widget_sample, status != null)
            views.setTextViewText(R.id.widget_sample, status.orEmpty())
            views.show(R.id.widget_date, next != null)
            views.setTextViewText(R.id.widget_date, next?.date?.format(fullDate).orEmpty())
            // Prefer a single centred line beneath the icons, keeping the full names for TalkBack.
            val useLongNames = width - 20 >= details.length * 7
            views.setTextViewText(R.id.widget_bins, if (useLongNames) details else shortNames ?: details)
            views.drawIcons(next != null)
        } else {
            drawSmall(views, size, width, height)
        }
        return views
    }

    private fun drawSmall(views: RemoteViews, size: WidgetSize, width: Int, height: Int) {
        val tile = size == WidgetSize.TILE
        val strip = size == WidgetSize.STRIP
        val density = context.resources.displayMetrics.density
        val horizontal = (density * if (width < 65) 3 else 9).roundToInt()
        val vertical = (density * if (height < 60) 2 else 6).roundToInt()
        views.setViewPadding(R.id.widget_card, horizontal, vertical, horizontal, vertical)
        val date = next?.date
        val format = when {
            tile && width < 55 -> numericDate
            tile || (strip && status != null && width < 160) -> shortDate
            else -> fullDate
        }
        val title = date?.format(format) ?: context.getString(when {
            missing -> R.string.widget_refresh
            tile -> R.string.widget_empty_tile
            else -> R.string.widget_empty_heading
        })
        val showHeader = !strip && (status != null || height >= 68)
        val header = status ?: when {
            date == null -> null
            tile -> date.format(weekday)
            else -> heading
        }
        views.show(R.id.widget_heading, showHeader && header != null)
        val label = if (tile && status != null) status.lowercase(Locale.UK).replaceFirstChar { it.uppercase() } else header
        views.setTextViewText(R.id.widget_heading, label.orEmpty())
        views.setTextViewText(R.id.widget_date, if (strip && status != null) {
            context.getString(R.string.widget_short_status, status, title)
        } else title)

        val showIcons = date != null && (!showHeader || height >= 68)
        views.drawIcons(showIcons)
        val showNames = !tile && height >= (if (strip) 68 else 84) &&
            (shortNames == null || width >= 28 + shortNames.length * 5)
        views.show(R.id.widget_bins, showNames)
        views.setTextViewText(R.id.widget_bins, shortNames ?: context.getString(R.string.widget_open))
    }

    private fun RemoteViews.drawIcons(visible: Boolean) {
        show(R.id.widget_icons, visible && next != null)
        if (visible && next != null) setImageViewBitmap(R.id.widget_icons, icons)
    }

    private fun RemoteViews.show(id: Int, visible: Boolean) {
        setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)
    }
}
