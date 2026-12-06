package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthGridTest {

    private fun event(id: String, start: Long, end: Long) =
        CalendarEvent(id, "课程", "#3b82f6", id, start, end)

    @Test
    fun build_startsOnTheMondayOnOrBeforeTheFirstAndCoversSixWeeks() {
        val december = Dates.fromDate(2026, 11, 15)
        val cells = MonthGrid.build(emptyList(), december)

        assertEquals(MonthGrid.CELL_COUNT, cells.size)
        assertEquals(Dates.fromDate(2026, 10, 30), cells.first().millis) // Mon Nov 30
        assertFalse(cells.first().inMonth)
        assertEquals(Dates.fromDate(2026, 11, 1), cells[1].millis)
        assertTrue(cells[1].inMonth)
        assertEquals(31, cells.count { it.inMonth })
        assertEquals(Dates.fromDate(2027, 0, 10), cells.last().millis)
    }

    @Test
    fun scheduledMillis_countsOverlappingTimeOnlyOnce() {
        val day = Dates.fromDate(2026, 11, 5)
        val events = listOf(
            event("a", Dates.atTime(day, 8, 0), Dates.atTime(day, 10, 0)),
            event("b", Dates.atTime(day, 9, 0), Dates.atTime(day, 11, 0)),
        )

        assertEquals(3 * 3_600_000L, MonthGrid.scheduledMillis(events, day))
    }

    @Test
    fun scheduledMillis_clipsEventsToTheDayAndCountsEachDaySeparately() {
        val day = Dates.fromDate(2026, 11, 5)
        val next = Dates.addDays(day, 1)
        val overnight = event("late", Dates.atTime(day, 23, 0), Dates.atTime(next, 1, 0))

        assertEquals(3_600_000L, MonthGrid.scheduledMillis(listOf(overnight), day))
        assertEquals(3_600_000L, MonthGrid.scheduledMillis(listOf(overnight), next))
        assertEquals(1, MonthGrid.eventsForDay(listOf(overnight), day).size)
        assertEquals(1, MonthGrid.eventsForDay(listOf(overnight), next).size)
    }

    @Test
    fun build_fillsEachDayAndCountsItsEvents() {
        val december = Dates.fromDate(2026, 11, 15)
        val eventDay = Dates.fromDate(2026, 11, 5)
        val cells = MonthGrid.build(
            listOf(
                event("a", Dates.atTime(eventDay, 8, 0), Dates.atTime(eventDay, 9, 0)),
                event("b", Dates.atTime(eventDay, 12, 0), Dates.atTime(eventDay, 14, 0)),
            ),
            december,
        )

        val cell = cells.single { Dates.isSameDay(it.millis, eventDay) }
        assertEquals(3 * 3_600_000L, cell.scheduledMillis)
        assertEquals(2, cell.eventCount)
    }

    @Test
    fun heatFraction_clampsToZeroThroughOne() {
        assertEquals(0f, MonthGrid.heatFraction(0L))
        assertEquals(0.5f, MonthGrid.heatFraction(6 * 3_600_000L))
        assertEquals(1f, MonthGrid.heatFraction(12 * 3_600_000L))
        assertEquals(1f, MonthGrid.heatFraction(20 * 3_600_000L))
    }
}
