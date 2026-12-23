package dev.local.binpreview

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    private val today = LocalDate.of(2026, 12, 21)

    @Test fun demoScheduleIsDeterministicAndStartsTomorrow() {
        val expected = DemoScheduleSource.load(today)
        assertEquals(expected, DemoScheduleSource.load(today))
        assertEquals(today.plusDays(1), expected.first().date)
        assertEquals(listOf(BinType.FOOD, BinType.PAPER, BinType.REFUSE), expected.first().bins)
        assertEquals(BinType.GARDEN, expected[1].bins.single())
        assertTrue(expected.any { BinType.RECYCLING in it.bins })
        assertTrue(expected.size >= 6)
    }

    @Test fun filtersPastAndHiddenBinsAndDropsEmptyDays() {
        val input = listOf(
            CollectionDay(today.minusDays(1), listOf(BinType.FOOD)),
            CollectionDay(today.plusDays(2), listOf(BinType.FOOD, BinType.PAPER)),
            CollectionDay(today.plusDays(1), listOf(BinType.GARDEN)),
            CollectionDay(today.plusDays(3), listOf(BinType.REFUSE))
        )
        assertEquals(
            listOf(
                CollectionDay(today.plusDays(1), listOf(BinType.GARDEN)),
                CollectionDay(today.plusDays(2), listOf(BinType.PAPER))
            ),
            visibleSchedule(input, today, setOf(BinType.FOOD, BinType.REFUSE))
        )
    }

    @Test fun mergesSameDateDeduplicatesAndSorts() {
        val later = today.plusDays(4)
        val earlier = today.plusDays(1)
        val input = listOf(
            CollectionDay(later, listOf(BinType.FOOD)),
            CollectionDay(earlier, listOf(BinType.PAPER, BinType.FOOD)),
            CollectionDay(later, listOf(BinType.FOOD, BinType.GARDEN))
        )
        assertEquals(
            listOf(
                CollectionDay(earlier, listOf(BinType.PAPER, BinType.FOOD)),
                CollectionDay(later, listOf(BinType.FOOD, BinType.GARDEN))
            ),
            visibleSchedule(input, today, emptySet())
        )
    }

    @Test fun includesTodayAndReturnsNothingWhenAllBinsAreHidden() {
        val input = listOf(
            CollectionDay(today, listOf(BinType.FOOD, BinType.PAPER)),
            CollectionDay(today.plusDays(1), listOf(BinType.GARDEN))
        )
        assertEquals(input, visibleSchedule(input, today, emptySet()))
        assertEquals(emptyList<CollectionDay>(), visibleSchedule(input, today, BinType.values().toSet()))
    }
}
