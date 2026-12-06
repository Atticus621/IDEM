package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.CalendarEvent

/** One cell of the month heat-map. */
data class MonthDayCell(
    /** Local 00:00 of the day. */
    val millis: Long,
    /** False for the leading/trailing days that belong to adjacent months. */
    val inMonth: Boolean,
    /** Actual scheduled time on this day (overlaps counted once). */
    val scheduledMillis: Long,
    /** Number of events intersecting this day. */
    val eventCount: Int,
)

/**
 * Pure month-grid + heat-map rules.
 *
 * The heat value is the union of the events' durations on that day, clipped to
 * the calendar day, so two overlapping 1h events count as 1h of scheduled
 * time rather than 2h. Colour interpolation stays in the UI; this layer only
 * produces the 0..1 fraction.
 */
object MonthGrid {
    const val COLUMNS = 7
    const val ROWS = 6
    const val CELL_COUNT = COLUMNS * ROWS

    /** 12 hours of scheduled time fills the scale completely. */
    const val HEAT_FULL_MILLIS: Long = 12L * 60 * 60 * 1000

    fun build(events: List<CalendarEvent>, monthAnchor: Long): List<MonthDayCell> {
        val monthStart = Dates.startOfMonth(monthAnchor)
        val gridStart = Dates.startOfWeek(monthStart)
        return (0 until CELL_COUNT).map { index ->
            val dayStart = Dates.addDays(gridStart, index)
            MonthDayCell(
                millis = dayStart,
                inMonth = Dates.isSameMonth(dayStart, monthStart),
                scheduledMillis = scheduledMillis(events, dayStart),
                eventCount = eventsForDay(events, dayStart).size,
            )
        }
    }

    /** Events that intersect the local day starting at [dayStart]. */
    fun eventsForDay(events: List<CalendarEvent>, dayStart: Long): List<CalendarEvent> {
        val dayEnd = Dates.addDays(dayStart, 1)
        return events.filter { it.start < dayEnd && it.end > dayStart }
    }

    /** Union of the event durations on [dayStart], clipped to the day. */
    fun scheduledMillis(events: List<CalendarEvent>, dayStart: Long): Long {
        val dayEnd = Dates.addDays(dayStart, 1)
        val segments = events.mapNotNull { event ->
            val start = maxOf(event.start, dayStart)
            val end = minOf(event.end, dayEnd)
            if (end > start) start to end else null
        }.sortedBy { it.first }
        if (segments.isEmpty()) return 0L

        var total = 0L
        var currentStart = segments.first().first
        var currentEnd = segments.first().second
        for ((start, end) in segments.drop(1)) {
            if (start <= currentEnd) {
                if (end > currentEnd) currentEnd = end
            } else {
                total += currentEnd - currentStart
                currentStart = start
                currentEnd = end
            }
        }
        return total + (currentEnd - currentStart)
    }

    /** 0 = no scheduled time, 1 = [HEAT_FULL_MILLIS] or more. */
    fun heatFraction(scheduledMillis: Long): Float =
        (scheduledMillis.toFloat() / HEAT_FULL_MILLIS.toFloat()).coerceIn(0f, 1f)
}
