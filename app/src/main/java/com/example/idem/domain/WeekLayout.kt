package com.example.idem.domain

import com.example.idem.data.model.CalendarEvent

/**
 * A single event clipped to the visible week grid, expressed as fractions of
 * the grid height so the composable never recomputes temporal geometry.
 */
data class WeekEventBlock(
    val event: CalendarEvent,
    val topFraction: Float,
    val heightFraction: Float,
    val overlapping: List<CalendarEvent>,
)

/**
 * Pure layout for the Week calendar. The historically buggy part of the app
 * (multi-hour events, clipping, overlap badges) now has exactly one
 * implementation and a regression test suite.
 */
object WeekLayout {
    const val FIRST_HOUR = 7
    const val LAST_HOUR = 22
    const val HOUR_COUNT = LAST_HOUR - FIRST_HOUR + 1
    const val GRID_MILLIS = HOUR_COUNT * 60L * 60L * 1000L

    fun gridTop(dayStart: Long): Long = dayStart + FIRST_HOUR * 60L * 60L * 1000L
    fun gridBottom(dayStart: Long): Long = dayStart + (LAST_HOUR + 1) * 60L * 60L * 1000L

    /** Events that intersect the visible 07:00–23:00 window of [dayStart]. */
    fun eventsForDay(events: List<CalendarEvent>, dayStart: Long): List<CalendarEvent> {
        val top = gridTop(dayStart)
        val bottom = gridBottom(dayStart)
        return events.filter { it.start < bottom && it.end > top }
    }

    fun build(events: List<CalendarEvent>, dayStart: Long): List<WeekEventBlock> {
        val top = gridTop(dayStart)
        val bottom = gridBottom(dayStart)
        val visible = eventsForDay(events, dayStart)
        return visible.mapNotNull { event ->
            val clippedTop = maxOf(event.start, top)
            val clippedBottom = minOf(event.end, bottom)
            if (clippedBottom <= clippedTop) return@mapNotNull null
            val overlapping = visible.filter { other ->
                other.id != event.id && other.start < event.end && other.end > event.start
            }
            WeekEventBlock(
                event = event,
                topFraction = (clippedTop - top).toFloat() / GRID_MILLIS.toFloat(),
                heightFraction = (clippedBottom - clippedTop).toFloat() / GRID_MILLIS.toFloat(),
                overlapping = overlapping,
            )
        }
    }
}
