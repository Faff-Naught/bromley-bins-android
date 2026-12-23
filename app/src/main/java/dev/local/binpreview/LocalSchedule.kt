package dev.local.binpreview

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

fun binPrefs(context: Context) = context.getSharedPreferences("bin-preview", Context.MODE_PRIVATE)

// Only the chosen address survives the search. The postcode query and other matches stay in memory.
internal fun SharedPreferences.savedAddress(): CouncilAddress? {
    val id = getString("propertyId", null) ?: return null
    val label = getString("addressLabel", null) ?: return null
    return CouncilAddress(id, label)
}

internal const val CACHE = "collectionsJson"
internal const val CHECKED = "checkedAt"
internal const val FAILURE = "refreshFailure"

// Addresses saved by 0.3 were explicitly for a local demo. Ask before connecting them.
internal fun SharedPreferences.connectedId(): String? =
    savedAddress()?.propertyId?.takeIf { getBoolean("liveEnabled", false) }

internal fun SharedPreferences.saveAddress(address: CouncilAddress?) = synchronized(this) {
    val previous = connectedId()
    edit {
        remove(SAMPLE_CHOSEN)
        putString("propertyId", address?.propertyId)
        putString("addressLabel", address?.label)
        putBoolean("liveEnabled", address != null)
        if (previous != address?.propertyId) {
            remove(CACHE)
            remove(CHECKED)
            remove(FAILURE)
            remove("reminderDeliveredDate")
        }
        // A switch tried in the demo is not an opt-in to real notifications.
        if (previous == null || address == null) putBoolean("reminderEnabled", false)
    }
}

fun hiddenBins(context: Context): Set<BinType> {
    val names = binPrefs(context).getStringSet("hidden", emptySet()).orEmpty()
    return BinType.entries.filterTo(mutableSetOf()) { it.name in names }
}

fun liveSchedule(context: Context): LiveSchedule? {
    val prefs = binPrefs(context)
    val id = prefs.connectedId() ?: return null
    val json = prefs.getString(CACHE, null) ?: return null
    return try {
        parseSchedule(json, id)
    } catch (_: IOException) {
        null
    }
}

fun currentDays(context: Context, today: LocalDate): List<CollectionDay> {
    val days = if (binPrefs(context).savedAddress() == null) DemoScheduleSource.load(today)
        else liveSchedule(context)?.days.orEmpty()
    return visibleSchedule(days, today, hiddenBins(context))
}

fun reminderPlan(context: Context, now: Instant): ReminderPlan? {
    val prefs = binPrefs(context)
    if (!prefs.getBoolean("reminderEnabled", false)) return null
    val minutes = prefs.getInt("reminderMinute", 19 * 60).coerceIn(0, 1439)
    return liveSchedule(context)?.automaticReminder(now, LocalTime.of(minutes / 60, minutes % 60), hiddenBins(context))
}

internal fun ScheduleSource.automaticReminder(
    now: Instant,
    time: LocalTime,
    hidden: Set<BinType>
): ReminderPlan? {
    // The sample can be previewed but must never trigger a collection alarm.
    if (isSample) return null
    val today = now.atZone(London).toLocalDate()
    return nextReminder(visibleSchedule(load(today), today, hidden), now, time)
}
