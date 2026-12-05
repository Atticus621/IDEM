package com.example.idem.domain

import com.example.idem.core.Dates

data class EventSpan(val start: Long, val end: Long)

sealed interface EventTimeResult {
    data class Ok(val span: EventSpan) : EventTimeResult
    data class Invalid(val message: String) : EventTimeResult
}

/** Validates a Week event's explicit start + end time fields. */
object EventTimeInput {
    fun resolve(
        dayMillis: Long,
        startHourText: String,
        startMinuteText: String,
        endHourText: String,
        endMinuteText: String,
    ): EventTimeResult {
        val sh = startHourText.toIntOrNull()
        val sm = startMinuteText.toIntOrNull()
        val eh = endHourText.toIntOrNull()
        val em = endMinuteText.toIntOrNull()
        if (sh == null || sm == null || eh == null || em == null ||
            sh !in 0..23 || sm !in 0..59 || eh !in 0..23 || em !in 0..59
        ) {
            return EventTimeResult.Invalid("Invalid time: hour 00–23, minute 00–59.")
        }
        val start = Dates.atTime(dayMillis, sh, sm)
        val end = Dates.atTime(dayMillis, eh, em)
        if (end <= start) return EventTimeResult.Invalid("End time must be after start time.")
        return EventTimeResult.Ok(EventSpan(start, end))
    }
}
