package dev.local.binpreview

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalScheduleTest {
    private val today = LocalDate.of(2026, 12, 20)
    private val now = Instant.parse("2026-12-20T12:00:00Z")
    private val reminderTime = LocalTime.of(19, 0)

    @Test
    fun sampleScheduleNeverCreatesAutomaticReminder() {
        val plan = DemoScheduleSource.automaticReminder(now, reminderTime, emptySet())

        assertNull(plan)
    }

    @Test
    fun nonSampleScheduleFiltersBinsAndSkipsHiddenCollectionDay() {
        val source = TestScheduleSource(
            listOf(
                CollectionDay(today.plusDays(1), listOf(BinType.FOOD)),
                CollectionDay(today.plusDays(2), listOf(BinType.FOOD, BinType.PAPER)),
                CollectionDay(today.plusDays(3), listOf(BinType.GARDEN))
            )
        )

        val plan = source.automaticReminder(now, reminderTime, setOf(BinType.FOOD))

        assertEquals(today.plusDays(2), plan?.day?.date)
        assertEquals(listOf(BinType.PAPER), plan?.day?.bins)
        assertEquals(Instant.parse("2026-12-21T19:00:00Z"), plan?.at)
    }

    @Test
    fun allHiddenCollectionsProduceNoAutomaticReminder() {
        val source = TestScheduleSource(
            listOf(
                CollectionDay(today.plusDays(1), listOf(BinType.FOOD)),
                CollectionDay(today.plusDays(2), listOf(BinType.PAPER))
            )
        )

        val plan = source.automaticReminder(
            now,
            reminderTime,
            setOf(BinType.FOOD, BinType.PAPER)
        )

        assertNull(plan)
    }

    private class TestScheduleSource(
        private val days: List<CollectionDay>
    ) : ScheduleSource {
        override val isSample = false

        override fun load(today: LocalDate): List<CollectionDay> = days
    }
}
