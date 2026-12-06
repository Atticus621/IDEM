package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.TimeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordQueriesTest {

    private val day = Dates.fromDate(2026, 11, 5) // 2026-12-05

    private fun rec(id: String, at: Long, main: String = "Study") = TimeRecord(
        id = id,
        mainName = main,
        mainColor = "#3b82f6",
        subName = "",
        subColor = "",
        timestamp = at,
        displayTime = Dates.fullDateTime(at),
    )

    @Test
    fun recordDuration_runsUntilTheNextRecord() {
        val phone = rec("phone", Dates.atTime(day, 7, 0), "Phone")
        val study = rec("study", Dates.atTime(day, 10, 0))
        val now = Dates.atTime(day, 12, 0)

        val rows = RecordQueries.rowsForDay(listOf(phone, study), day, now)

        assertEquals(2, rows.size)
        val phoneSpan = (rows[0] as DayRecordRow.Actual).span
        assertEquals(3 * 3_600_000L, phoneSpan.durationMillis)
        assertFalse(phoneSpan.ongoing)

        val studySpan = (rows[1] as DayRecordRow.Actual).span
        assertEquals(2 * 3_600_000L, studySpan.durationMillis)
        assertTrue(studySpan.ongoing)
    }

    @Test
    fun ongoingRecordDurationGrowsWithNow() {
        val phone = rec("phone", Dates.atTime(day, 7, 0), "Phone")
        val rows = RecordQueries.rowsForDay(listOf(phone), day, Dates.atTime(day, 10, 0))
        val span = (rows.single() as DayRecordRow.Actual).span
        assertEquals(3 * 3_600_000L, span.durationMillis)
        assertTrue(span.ongoing)
    }

    @Test
    fun nextDay_showsCrossDayContinuationWithOriginDate() {
        val sleep = rec("sleep", Dates.atTime(day, 23, 0), "Sleep")
        val nextDay = Dates.addDays(day, 1)
        val study = rec("study", Dates.atTime(nextDay, 10, 0))

        val rows = RecordQueries.rowsForDay(
            listOf(sleep, study),
            nextDay,
            Dates.atTime(nextDay, 12, 0),
        )

        assertEquals(2, rows.size)
        val cont = (rows[0] as DayRecordRow.Continued).continuation
        assertEquals("sleep", cont.record.id)
        assertEquals(Dates.atTime(day, 23, 0), cont.originStart)
        assertEquals(Dates.atTime(nextDay, 10, 0), cont.until)
        assertEquals(1, cont.dayIndex)
        assertEquals(11 * 3_600_000L, cont.durationMillis)
        assertFalse(cont.ongoing)

        assertEquals("study", (rows[1] as DayRecordRow.Actual).span.record.id)
    }

    @Test
    fun multiDaySpan_marksEveryDayWithItsDayNumber() {
        val start = Dates.atTime(day, 23, 0)
        val sleep = rec("sleep", start, "Sleep")
        val end = Dates.atTime(Dates.addDays(day, 3), 9, 0)
        val study = rec("study", end)
        val records = listOf(sleep, study)

        val day2 = RecordQueries.rowsForDay(records, Dates.addDays(day, 1), end)
        val c2 = (day2.single() as DayRecordRow.Continued).continuation
        assertEquals(1, c2.dayIndex)
        assertEquals(Dates.addDays(day, 2), c2.until) // past day ends at midnight
        assertEquals("2026-12-05 23:00", Dates.dateTimeMinute(c2.originStart))

        val day3 = RecordQueries.rowsForDay(records, Dates.addDays(day, 2), end)
        val c3 = (day3.single() as DayRecordRow.Continued).continuation
        assertEquals(2, c3.dayIndex)
        assertEquals(Dates.addDays(day, 3), c3.until)

        val day4 = RecordQueries.rowsForDay(records, Dates.addDays(day, 3), end)
        val c4 = (day4.first() as DayRecordRow.Continued).continuation
        assertEquals(3, c4.dayIndex)
        assertEquals(end, c4.until)
    }

    @Test
    fun ongoingCrossDayContinuation_livesUntilNow() {
        val sleep = rec("sleep", Dates.atTime(day, 23, 0), "Sleep")
        val nextDay = Dates.addDays(day, 1)
        val now = Dates.atTime(nextDay, 12, 0)

        val cont = (RecordQueries.rowsForDay(listOf(sleep), nextDay, now)
            .single() as DayRecordRow.Continued).continuation

        assertEquals(now, cont.until)
        assertTrue(cont.ongoing)
        assertEquals(13 * 3_600_000L, cont.durationMillis)
    }

    @Test
    fun futureDayHasNoContinuation() {
        val sleep = rec("sleep", Dates.atTime(day, 23, 0), "Sleep")
        val now = Dates.atTime(Dates.addDays(day, 1), 12, 0)
        val future = Dates.addDays(day, 3)

        assertTrue(RecordQueries.rowsForDay(listOf(sleep), future, now).isEmpty())
    }

    @Test
    fun currentActivity_returnsLatestRecordAndElapsed() {
        val phone = rec("phone", Dates.atTime(day, 7, 0), "Phone")
        val study = rec("study", Dates.atTime(day, 10, 0))

        val current = RecordQueries.currentActivity(
            listOf(phone, study),
            Dates.atTime(day, 12, 30),
        )!!

        assertEquals("study", current.record.id)
        assertEquals(150 * 60_000L, current.elapsedMillis)
    }

    @Test
    fun currentActivity_isNullBeforeTheFirstRecord() {
        val phone = rec("phone", Dates.atTime(day, 7, 0), "Phone")
        assertNull(RecordQueries.currentActivity(listOf(phone), Dates.atTime(day, 6, 0)))
    }
}
