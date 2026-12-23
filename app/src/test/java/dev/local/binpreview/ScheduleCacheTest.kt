package dev.local.binpreview

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleCacheTest {
    private val now = Instant.parse("2026-12-22T12:00:00Z")
    private val today = LocalDate.parse("2026-12-22")

    @Test
    fun refreshesWhenMissingOrCheckedTimestampInvalid() {
        val live = schedule("a", now, days(today.plusDays(1)))
        assertTrue(needsRefresh(1, now, null))
        assertTrue(needsRefresh(0, now, live))
        assertTrue(needsRefresh(-1, now, live))
        assertTrue(needsRefresh(now.toEpochMilli() + 1, now, live))
    }

    @Test
    fun refreshesAtSixHoursOrOneHourForStaleCache() {
        val fresh = schedule("a", now, days(today.plusDays(1)))
        val stale = fresh.copy(stale = true)
        assertFalse(needsRefresh(now.minusSeconds(6 * 3600L - 1).toEpochMilli(), now, fresh))
        assertTrue(needsRefresh(now.minusSeconds(6 * 3600L).toEpochMilli(), now, fresh))
        assertFalse(needsRefresh(now.minusSeconds(3600L - 1).toEpochMilli(), now, stale))
        assertTrue(needsRefresh(now.minusSeconds(3600L).toEpochMilli(), now, stale))
    }

    @Test
    fun considersStaleFlagAndTwentyFourHourAge() {
        assertTrue(isOutdated(schedule("a", now.minusSeconds(24 * 3600L + 1), emptyList()), now))
        assertFalse(isOutdated(schedule("a", now.minusSeconds(24 * 3600L), emptyList()), now))
        assertTrue(isOutdated(schedule("a", now, emptyList(), stale = true), now))
        assertFalse(isOutdated(schedule("a", now, emptyList()), now))
    }

    @Test
    fun previousScheduleIsKeptForEmptyUpcomingResponseOrOlderUpdate() {
        val previous = schedule("a", now, days(today.plusDays(1)))
        val emptyResponse = schedule("a", now.plusSeconds(1), days(today.minusDays(1)))
        val olderResponse = schedule("a", now.minusSeconds(1), days(today.plusDays(2)))
        assertTrue(keepPrevious(previous, emptyResponse, today))
        assertTrue(keepPrevious(previous, olderResponse, today))
        assertFalse(keepPrevious(previous, schedule("a", now.plusSeconds(1), days(today.plusDays(2))), today))
    }

    @Test
    fun dateRolloverUsesTodayAndDoesNotReuseAnotherProperty() {
        val previous = schedule("a", now, days(today))
        val noUpcoming = schedule("a", now.plusSeconds(1), days(today.minusDays(1)))
        assertFalse(keepPrevious(previous, noUpcoming, today.minusDays(1)))
        assertTrue(keepPrevious(previous, noUpcoming, today))
        assertFalse(keepPrevious(previous, noUpcoming, today.plusDays(1)))
        assertFalse(keepPrevious(previous, schedule("b", now, emptyList()), today))
    }

    private fun days(vararg dates: LocalDate) = dates.map { CollectionDay(it, listOf(BinType.FOOD)) }

    private fun schedule(
        id: String,
        updated: Instant,
        days: List<CollectionDay>,
        stale: Boolean = false
    ) = LiveSchedule(id, days, updated, stale)
}
