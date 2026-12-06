package com.example.idem.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DatesTest {

    @Test
    fun startOfWeek_isMondayAtMidnight() {
        val wednesday = Dates.fromDate(2026, 11, 9) // any date; week-start logic is relative
        val start = Dates.startOfWeek(wednesday)
        val cal = Calendar.getInstance().apply { timeInMillis = start }

        assertEquals(Calendar.MONDAY, cal.get(Calendar.DAY_OF_WEEK))
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertTrue(start <= wednesday)
        assertTrue(Dates.addDays(start, 7) > wednesday)
    }

    @Test
    fun normalizeDateKey_padsSingleDigitMonthAndDay() {
        assertEquals("2026-12-05", Dates.normalizeDateKey("2026-12-5"))
        assertEquals("2026-01-02", Dates.normalizeDateKey("2026-1-2"))
        assertEquals("2026-12-05", Dates.normalizeDateKey("2026-12-05"))
    }

    @Test
    fun normalizeDateKey_leavesInvalidValuesAlone() {
        assertEquals("not-a-date", Dates.normalizeDateKey("not-a-date"))
        assertEquals("2026-13-01", Dates.normalizeDateKey("2026-13-01"))
    }

    @Test
    fun atTime_combinesDayAndWallClock() {
        val day = Dates.fromDate(2026, 11, 5)
        val millis = Dates.atTime(day, 8, 5)
        assertEquals("08:05", Dates.hhmm(millis))
        assertTrue(Dates.isSameDay(day, millis))
    }

    @Test
    fun mondayIndex_mapsWeekdaysToZeroThroughSix() {
        val monday = Dates.startOfWeek(Dates.fromDate(2026, 11, 9))
        for (i in 0..6) {
            assertEquals(i, Dates.mondayIndex(Dates.addDays(monday, i)))
        }
    }

    @Test
    fun durationText_isCompactAndReadable() {
        assertEquals("<1m", Dates.durationText(30_000))
        assertEquals("45m", Dates.durationText(45 * 60_000L))
        assertEquals("3h", Dates.durationText(3 * 3_600_000L))
        assertEquals("3h 12m", Dates.durationText(3 * 3_600_000L + 12 * 60_000L))
        assertEquals("2d 4h", Dates.durationText(52 * 3_600_000L))
    }

    @Test
    fun monthHelpers_normalizeMonthsAndLabels() {
        val midMonth = Dates.fromDate(2026, 11, 15)
        assertEquals(Dates.fromDate(2026, 11, 1), Dates.startOfMonth(midMonth))
        assertEquals(Dates.fromDate(2026, 10, 1), Dates.addMonths(midMonth, -1))
        assertEquals(Dates.fromDate(2027, 0, 1), Dates.addMonths(midMonth, 1))
        assertTrue(Dates.isSameMonth(midMonth, Dates.fromDate(2026, 11, 1)))
        assertTrue(!Dates.isSameMonth(midMonth, Dates.fromDate(2026, 10, 30)))
        assertEquals("December 2026", Dates.monthLabel(midMonth))
        assertEquals(15, Dates.dayOfMonth(midMonth))
    }

    @Test
    fun daysBetween_countsCalendarDays() {
        val day = Dates.fromDate(2026, 11, 5)
        assertEquals(1, Dates.daysBetween(day, Dates.addDays(day, 1)))
        assertEquals(3, Dates.daysBetween(day, Dates.addDays(day, 3)))
        assertEquals(0, Dates.daysBetween(day, Dates.atTime(day, 23, 59)))
    }
}
