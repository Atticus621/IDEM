package com.example.idem.domain

import com.example.idem.core.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventTimeTest {

    private val day = Dates.fromDate(2026, 11, 5)

    @Test
    fun validWindow_isBuiltFromTheSameDay() {
        val result = EventTimeInput.resolve(day, "08", "05", "13", "00")
        assertTrue(result is EventTimeResult.Ok)
        val span = (result as EventTimeResult.Ok).span
        assertEquals("08:05", Dates.hhmm(span.start))
        assertEquals("13:00", Dates.hhmm(span.end))
        assertTrue(Dates.isSameDay(day, span.start))
    }

    @Test
    fun endBeforeOrEqualStart_isRejected() {
        assertTrue(EventTimeInput.resolve(day, "13", "00", "13", "00") is EventTimeResult.Invalid)
        assertTrue(EventTimeInput.resolve(day, "14", "00", "13", "00") is EventTimeResult.Invalid)
    }

    @Test
    fun invalidNumber_isRejected() {
        assertTrue(EventTimeInput.resolve(day, "", "00", "13", "00") is EventTimeResult.Invalid)
        assertTrue(EventTimeInput.resolve(day, "08", "00", "24", "00") is EventTimeResult.Invalid)
    }
}
