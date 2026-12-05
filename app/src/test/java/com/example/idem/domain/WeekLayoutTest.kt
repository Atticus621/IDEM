package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekLayoutTest {

    private val day = Dates.fromDate(2026, 11, 5)

    private fun event(id: String, startHour: Int, endHour: Int, title: String = id): CalendarEvent =
        CalendarEvent(
            id = id,
            categoryName = "课程",
            categoryColor = "#3b82f6",
            title = title,
            start = Dates.atTime(day, startHour, 0),
            end = Dates.atTime(day, endHour, 0),
        )

    private val hourFraction = 1f / WeekLayout.HOUR_COUNT.toFloat()

    @Test
    fun multiHourEvent_spansTheWholeRangeAsOneBlock() {
        val block = WeekLayout.build(listOf(event("a", 7, 13)), day).single()
        assertEquals(0f, block.topFraction, 0.0001f)
        assertEquals(6f * hourFraction, block.heightFraction, 0.0001f)
    }

    @Test
    fun eventStartingBeforeGrid_isClippedToGridTop() {
        val block = WeekLayout.build(listOf(event("a", 6, 9)), day).single()
        assertEquals(0f, block.topFraction, 0.0001f)
        assertEquals(2f * hourFraction, block.heightFraction, 0.0001f)
    }

    @Test
    fun eventEndingAfterGrid_isClippedToGridBottom() {
        val block = WeekLayout.build(listOf(event("a", 21, 23)), day).single()
        assertEquals(14f * hourFraction, block.topFraction, 0.0001f)
        assertEquals(2f * hourFraction, block.heightFraction, 0.0001f)
    }

    @Test
    fun eventOutsideVisibleHours_isExcluded() {
        assertTrue(WeekLayout.build(listOf(event("a", 1, 6)), day).isEmpty())
        assertTrue(WeekLayout.build(listOf(event("a", 23, 24)), day).isEmpty())
    }

    @Test
    fun overlappingEventsReferenceEachOtherButNotThemselves() {
        val a = event("a", 8, 10)
        val b = event("b", 9, 11)
        val c = event("c", 12, 13)
        val blocks = WeekLayout.build(listOf(a, b, c), day)

        assertEquals(listOf("b"), blocks.first { it.event.id == "a" }.overlapping.map { it.id })
        assertEquals(listOf("a"), blocks.first { it.event.id == "b" }.overlapping.map { it.id })
        assertTrue(blocks.first { it.event.id == "c" }.overlapping.isEmpty())
    }

    @Test
    fun eventCrossingMidnightAppearsClippedOnTheNextDay() {
        val overnight = CalendarEvent(
            id = "night",
            categoryName = "课程",
            categoryColor = "#3b82f6",
            title = "night",
            start = Dates.atTime(Dates.addDays(day, -1), 22, 0),
            end = Dates.atTime(day, 9, 0),
        )
        val block = WeekLayout.build(listOf(overnight), day).single()
        assertEquals(0f, block.topFraction, 0.0001f)
        assertEquals(2f * hourFraction, block.heightFraction, 0.0001f)
    }
}
