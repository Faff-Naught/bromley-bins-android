package dev.local.binpreview

import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionsApiTest {
    // Synthetic ID used only in local parser tests.
    private val fixtureId = "0000000"
    private val payload = """
        {
          "propertyId":"$fixtureId",
          "collections":[
            {"date":"2026-12-29","type":"Food Waste collection","label":"Food Waste","normalizedType":"food"},
            {"date":"2027-01-05","normalizedType":"paper"},
            {"date":"2026-12-29","normalizedType":"food"},
            {"date":"2026-12-29","normalizedType":"new-stream"},
            {"date":"2027-01-05","normalizedType":"recycling"}
          ],
          "lastUpdated":"2026-12-22T10:13:45.919Z",
          "stale":false
        }
    """.trimIndent()

    @Test
    fun parsesAndGroupsSortedCollections() {
        val schedule = parseSchedule(payload, fixtureId)

        assertEquals(fixtureId, schedule.propertyId)
        assertFalse(schedule.isSample)
        assertEquals(Instant.parse("2026-12-22T10:13:45.919Z"), schedule.lastUpdated)
        assertFalse(schedule.stale)
        assertEquals(
            listOf(
                CollectionDay(LocalDate.parse("2026-12-29"), listOf(BinType.FOOD, BinType.OTHER)),
                CollectionDay(LocalDate.parse("2027-01-05"), listOf(BinType.PAPER, BinType.RECYCLING))
            ),
            schedule.days
        )
        assertEquals(schedule.days, schedule.load(LocalDate.parse("2030-01-01")))
    }

    @Test
    fun parsesStaleTrue() {
        assertTrue(parseSchedule(payload.replace("\"stale\":false", "\"stale\":true"), fixtureId).stale)
    }

    @Test
    fun rejectsWrongPropertyIdAndMalformedExpectedId() {
        assertFails { parseSchedule(payload, "123") }
        assertFails { parseSchedule(payload, "00/00000") }
    }

    @Test
    fun rejectsMalformedSchemaDatesAndTimestamps() {
        assertFails { parseSchedule("{}", fixtureId) }
        assertFails { parseSchedule(payload.replace("2026-12-29", "not-a-date"), fixtureId) }
        assertFails { parseSchedule(payload.replace("2026-12-22T10:13:45.919Z", "yesterday"), fixtureId) }
        assertFails { parseSchedule(payload.replace("\"stale\":false", "\"stale\":\"false\""), fixtureId) }
    }

    private fun assertFails(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Expected IOException")
        } catch (_: IOException) {
            // Expected.
        }
    }
}
