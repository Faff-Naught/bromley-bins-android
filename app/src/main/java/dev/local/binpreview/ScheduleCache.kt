package dev.local.binpreview

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

fun isOutdated(schedule: LiveSchedule, now: Instant): Boolean =
    schedule.stale || schedule.lastUpdated.plus(Duration.ofHours(24)).isBefore(now)

fun needsRefresh(checkedAt: Long, now: Instant, schedule: LiveSchedule?): Boolean {
    if (schedule == null || checkedAt <= 0L) return true
    val nowMillis = now.toEpochMilli()
    if (checkedAt > nowMillis) return true
    val ageLimit = if (schedule.stale) Duration.ofHours(1) else Duration.ofHours(6)
    return nowMillis - checkedAt >= ageLimit.toMillis()
}

fun keepPrevious(previous: LiveSchedule?, incoming: LiveSchedule, today: LocalDate): Boolean {
    if (previous == null || previous.propertyId != incoming.propertyId) return false
    val previousHasUpcoming = previous.days.any { !it.date.isBefore(today) }
    val incomingHasUpcoming = incoming.days.any { !it.date.isBefore(today) }
    return (previousHasUpcoming && !incomingHasUpcoming) || previous.lastUpdated.isAfter(incoming.lastUpdated)
}
