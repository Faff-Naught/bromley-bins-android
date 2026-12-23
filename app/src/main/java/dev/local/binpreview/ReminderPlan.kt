package dev.local.binpreview

import java.time.Instant
import java.time.LocalTime

data class ReminderPlan(val day: CollectionDay, val at: Instant)

/** Returns a scheduled collection only when its reminder is due today in London. */
internal fun dueReminder(
    plan: ReminderPlan?,
    scheduledAt: Instant,
    now: Instant,
    deliveredDate: String?
): CollectionDay? {
    val reminder = plan ?: return null
    if (reminder.at != scheduledAt || scheduledAt.isAfter(now)) return null
    if (now.atZone(London).toLocalDate() != reminder.day.date.minusDays(1)) return null
    if (deliveredDate == reminder.day.date.toString()) return null
    return reminder.day
}

/** Finds the next reminder, scheduled on the London calendar day before collection. */
fun nextReminder(days: List<CollectionDay>, now: Instant, time: LocalTime): ReminderPlan? {
    val today = now.atZone(London).toLocalDate()
    return visibleSchedule(days, today, emptySet())
        .asSequence()
        .map { day ->
            val at = day.date.minusDays(1).atTime(time).atZone(London).toInstant()
            ReminderPlan(day, at)
        }
        .filter { it.at.isAfter(now) }
        .minByOrNull { it.at }
}
