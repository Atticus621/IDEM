package com.example.idem.domain

import com.example.idem.core.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordTimeTest {

    private val viewDate = Dates.fromDate(2026, 11, 5)
    private val now = Dates.atTime(viewDate, 14, 30) + 12_000

    @Test
    fun blankFieldsOnToday_returnsNow() {
        val result = RecordTimeInput.resolve("", "", viewDate, now)
        assertTrue(result is RecordTimeResult.Ok)
        assertEquals(now, (result as RecordTimeResult.Ok).millis)
    }

    @Test
    fun blankFieldsOnAnotherDay_copiesCurrentWallClock() {
        val otherDay = Dates.addDays(viewDate, -1)
        val result = RecordTimeInput.resolve("", "", otherDay, now) as RecordTimeResult.Ok
        assertEquals("14:30", Dates.hhmm(result.millis))
        assertTrue(Dates.isSameDay(otherDay, result.millis))
    }

    @Test
    fun oneFieldMissing_isInvalid() {
        assertTrue(RecordTimeInput.resolve("08", "", viewDate, now) is RecordTimeResult.Invalid)
        assertTrue(RecordTimeInput.resolve("", "05", viewDate, now) is RecordTimeResult.Invalid)
    }

    @Test
    fun outOfRange_isInvalid() {
        assertTrue(RecordTimeInput.resolve("24", "00", viewDate, now) is RecordTimeResult.Invalid)
        assertTrue(RecordTimeInput.resolve("08", "60", viewDate, now) is RecordTimeResult.Invalid)
        assertTrue(RecordTimeInput.resolve("ab", "cd", viewDate, now) is RecordTimeResult.Invalid)
    }

    @Test
    fun validFields_buildTheViewedDaysTimestamp() {
        val result = RecordTimeInput.resolve("08", "05", viewDate, now) as RecordTimeResult.Ok
        assertEquals("08:05", Dates.hhmm(result.millis))
        assertTrue(Dates.isSameDay(viewDate, result.millis))
    }
}
