package dev.local.binpreview

import java.time.LocalDate
import java.time.ZoneId

val London: ZoneId = ZoneId.of("Europe/London")

enum class BinType(val label: String) {
    FOOD("Food waste"),
    RECYCLING("Mixed recycling"),
    PAPER("Paper and card"),
    REFUSE("General waste"),
    GARDEN("Garden waste"),
    OTHER("Other collection")
}

data class CollectionDay(val date: LocalDate, val bins: List<BinType>)

/** Local snapshot shared by the activity, alarms and widget. Fetch network data separately. */
interface ScheduleSource {
    val isSample: Boolean
    fun load(today: LocalDate): List<CollectionDay>
}

object DemoScheduleSource : ScheduleSource {
    override val isSample = true
    override fun load(today: LocalDate): List<CollectionDay> = listOf(
        CollectionDay(today.plusDays(1), listOf(BinType.FOOD, BinType.PAPER, BinType.REFUSE)),
        CollectionDay(today.plusDays(8), listOf(BinType.GARDEN)),
        CollectionDay(today.plusDays(15), listOf(BinType.FOOD, BinType.RECYCLING, BinType.REFUSE)),
        CollectionDay(today.plusDays(22), listOf(BinType.PAPER, BinType.GARDEN)),
        CollectionDay(today.plusDays(29), listOf(BinType.FOOD, BinType.PAPER, BinType.REFUSE)),
        CollectionDay(today.plusDays(36), listOf(BinType.RECYCLING, BinType.GARDEN)),
        CollectionDay(today.plusDays(43), listOf(BinType.FOOD, BinType.PAPER, BinType.REFUSE))
    )
}

fun visibleSchedule(
    days: List<CollectionDay>,
    today: LocalDate,
    hidden: Set<BinType>
): List<CollectionDay> = days
    .asSequence()
    .filter { !it.date.isBefore(today) }
    .groupBy { it.date }
    .map { (date, sameDate) ->
        CollectionDay(date, sameDate.flatMap { it.bins }.filterNot { it in hidden }.distinct())
    }
    .filter { it.bins.isNotEmpty() }
    .sortedBy { it.date }
