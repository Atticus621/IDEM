package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.TimeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RingSegmentsTest {

    private val day = Dates.fromDate(2026, 11, 5)
    private val dayStart = Dates.startOfDay(day)
    private val now = Dates.atTime(day, 10, 0)

    private fun record(at: Long, color: String, id: String = at.toString()): TimeRecord =
        TimeRecord(
            id = id,
            mainName = "Label",
            mainColor = color,
            subName = "",
            subColor = "",
            timestamp = at,
            displayTime = Dates.fullDateTime(at),
        )

    @Test
    fun noRecords_producesOneNeutralSegmentUntilNow() {
        val segments = RingSegments.build(emptyList(), day, now)
        assertEquals(1, segments.size)
        assertEquals(dayStart, segments[0].start)
        assertEquals(now, segments[0].end)
        assertEquals(null, segments[0].colorHex)
    }

    @Test
    fun priorRecordColorCarriesIntoTodaysFirstRecord() {
        val prior = record(Dates.atTime(Dates.addDays(day, -1), 23, 0), "#ff0000", "prior")
        val todayFirst = record(Dates.atTime(day, 7, 0), "#0000ff", "today")
        val segments = RingSegments.build(listOf(prior, todayFirst), day, now)

        assertEquals(2, segments.size)
        assertEquals("#ff0000", segments[0].colorHex) // 00:00 -> 07:00
        assertEquals("#0000ff", segments[1].colorHex) // 07:00 -> now
        assertEquals(now, segments[1].end)
    }

    @Test
    fun gapBeforeFirstRecordUsesNeutralColor() {
        val first = record(Dates.atTime(day, 7, 0), "#0000ff")
        val segments = RingSegments.build(listOf(first), day, now)
        assertEquals(2, segments.size)
        assertEquals(null, segments[0].colorHex)
        assertEquals(first.timestamp, segments[0].end)
    }

    @Test
    fun futureDayHasNoSegments() {
        val future = Dates.addDays(day, 1)
        assertTrue(RingSegments.build(emptyList(), future, now).isEmpty())
    }

    @Test
    fun pastDayIsCoveredUntilMidnight() {
        val record = record(Dates.atTime(day, 12, 0), "#00ff00")
        val afterThatDay = Dates.addDays(day, 1)
        val segments = RingSegments.build(listOf(record), day, afterThatDay)

        assertEquals(dayStart + Dates.DAY_MS, segments.last().end)
        assertEquals("#00ff00", segments.last().colorHex)
    }
}
