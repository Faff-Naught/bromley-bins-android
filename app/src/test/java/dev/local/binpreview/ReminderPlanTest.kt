package dev.local.binpreview

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class ReminderPlanTest {
    private fun plan(date: LocalDate, at: String) = ReminderPlan(
        CollectionDay(date, listOf(BinType.FOOD)), Instant.parse(at)
    )

    @Test fun deliversWhenAlarmArrivesLateOnReminderDate() {
        val p = plan(LocalDate.of(2026, 12, 22), "2026-12-21T18:00:00Z")
        assertSame(p.day, dueReminder(p, p.at, Instant.parse("2026-12-21T18:06:00Z"), null))
    }

    @Test fun rejectsAlreadyDeliveredAndRescheduledAlarm() {
        val p = plan(LocalDate.of(2026, 12, 22), "2026-12-21T18:00:00Z")
        assertNull(dueReminder(p, p.at, Instant.parse("2026-12-21T18:06:00Z"), "2026-12-22"))
        assertNull(dueReminder(p, Instant.parse("2026-12-21T18:01:00Z"), Instant.parse("2026-12-21T18:06:00Z"), null))
    }

    @Test fun rejectsNullPlanAndTooEarlyAlarm() {
        val p = plan(LocalDate.of(2026, 12, 22), "2026-12-21T18:00:00Z")
        assertNull(dueReminder(null, p.at, p.at, null))
        assertNull(dueReminder(p, p.at, Instant.parse("2026-12-21T17:59:59Z"), null))
    }

    @Test fun requiresThePreviousLondonDateAcrossBstBoundary() {
        val p = plan(LocalDate.of(2026, 3, 30), "2026-03-29T17:00:00Z")
        assertSame(p.day, dueReminder(p, p.at, Instant.parse("2026-03-29T17:06:00Z"), null))
        // Midnight in London is still the previous day in UTC.
        assertNull(dueReminder(p, p.at, Instant.parse("2026-03-29T23:00:00Z"), null))
    }

    @Test fun refreshDuringDelayRechecksCurrentBinsBeforeAdvancing() {
        val day = CollectionDay(LocalDate.of(2026, 12, 22), listOf(BinType.FOOD, BinType.PAPER))
        val later = day.copy(date = day.date.plusWeeks(1))
        val source = object : ScheduleSource {
            override val isSample = false
            override fun load(today: LocalDate) = listOf(day, later)
        }
        val at = Instant.parse("2026-12-21T18:00:00Z")
        val refresh = at.plusSeconds(360)
        val time = LocalTime.of(18, 0)
        val filtered = source.automaticReminder(at.minusSeconds(1), time, setOf(BinType.PAPER))
        assertEquals(listOf(BinType.FOOD), dueReminder(filtered, at, refresh, null)?.bins)
        val hidden = source.automaticReminder(at.minusSeconds(1), time, day.bins.toSet())
        assertNull(dueReminder(hidden, at, refresh, null))
        assertEquals(later, source.automaticReminder(refresh, time, emptySet())?.day)
    }

    @Test fun schedulesPreviousLondonCalendarDay() {
        val date = LocalDate.of(2026, 12, 22)
        val plan = nextReminder(listOf(CollectionDay(date, listOf(BinType.FOOD))), Instant.parse("2026-12-20T12:00:00Z"), LocalTime.of(19, 0))!!
        assertEquals(date, plan.day.date)
        assertEquals(Instant.parse("2026-12-21T19:00:00Z"), plan.at)
    }

    @Test fun skipsPastRemindersAndUsesNextVisibleCollection() {
        val today = LocalDate.of(2026, 12, 22)
        val days = listOf(CollectionDay(today, listOf(BinType.FOOD)), CollectionDay(today.plusDays(1), listOf(BinType.PAPER)))
        val plan = nextReminder(days, Instant.parse("2026-12-22T18:00:00Z"), LocalTime.of(19, 0))!!
        assertEquals(today.plusDays(1), plan.day.date)
        assertEquals(Instant.parse("2026-12-22T19:00:00Z"), plan.at)
    }

    @Test fun mergesGroupedDatesAndSkipsEmptyCollections() {
        val date = LocalDate.of(2026, 12, 25)
        val plan = nextReminder(listOf(
            CollectionDay(date, listOf(BinType.FOOD, BinType.PAPER)),
            CollectionDay(date, listOf(BinType.PAPER, BinType.GARDEN)),
            CollectionDay(date.plusDays(1), emptyList())
        ), Instant.parse("2026-12-23T12:00:00Z"), LocalTime.of(19, 0))!!
        assertEquals(listOf(BinType.FOOD, BinType.PAPER, BinType.GARDEN), plan.day.bins)
    }

    @Test fun handlesLondonSpringClockGap() {
        val date = LocalDate.of(2026, 3, 30)
        val plan = nextReminder(listOf(CollectionDay(date, listOf(BinType.FOOD))), Instant.parse("2026-03-28T12:00:00Z"), LocalTime.of(1, 30))!!
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), plan.at)
    }

    @Test fun skipsReminderAtOrBeforeNowAndEmptyInput() {
        val date = LocalDate.of(2026, 12, 22)
        assertNull(nextReminder(listOf(CollectionDay(date, listOf(BinType.FOOD))), Instant.parse("2026-12-21T19:00:00Z"), LocalTime.of(19, 0)))
        assertNull(nextReminder(emptyList(), Instant.EPOCH, LocalTime.NOON))
    }
}
