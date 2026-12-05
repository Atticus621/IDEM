package com.example.idem.util

import com.example.idem.core.Dates
import com.example.idem.data.model.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {

    private val day = Dates.fromDate(2026, 11, 5)

    @Test
    fun icsRoundTrip_preservesTitleCategoryLocationAndTimes() {
        val event = CalendarEvent(
            id = "e1",
            categoryName = "课程",
            categoryColor = "#3b82f6",
            title = "数学, 期中;考试",
            start = Dates.atTime(day, 8, 0),
            end = Dates.atTime(day, 10, 30),
            location = "A101",
        )
        val parsed = Schedule.parseIcs(Schedule.toIcs(listOf(event))).single()

        assertEquals(event.title, parsed.name)
        assertEquals("课程", parsed.category)
        assertEquals("A101", parsed.location)
        assertEquals(event.start / 1000, parsed.start / 1000)
        assertEquals(event.end / 1000, parsed.end / 1000)
    }

    @Test
    fun parseIcs_acceptsAllDayEvents() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            DTSTART:20261205
            SUMMARY:All day
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
        val parsed = Schedule.parseIcs(ics).single()
        assertEquals("00:00", Dates.hhmm(parsed.start))
        assertTrue(parsed.end > parsed.start)
    }

    @Test
    fun parseIcs_ignoresEventsWithoutSummaryOrWithInvalidRange() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            DTSTART:20261205T080000
            DTEND:20261205T090000
            END:VEVENT
            BEGIN:VEVENT
            DTSTART:20261205T100000
            DTEND:20261205T090000
            SUMMARY:Backwards
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
        assertTrue(Schedule.parseIcs(ics).isEmpty())
    }
}
