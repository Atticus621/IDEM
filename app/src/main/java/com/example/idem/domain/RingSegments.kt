package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.TimeRecord

/**
 * One coloured arc of the 24h ring. [colorHex] is null for the neutral
 * "nothing recorded" colour; the UI applies its own translucency.
 */
data class RingSegment(val start: Long, val end: Long, val colorHex: String?)

object RingSegments {

    /**
     * Splits the viewed day into arcs so the ring is covered by the colour of
     * whatever was recorded most recently. The last record before midnight
     * carries into the next day; a future day renders no arcs.
     */
    fun build(
        records: List<TimeRecord>,
        viewDateMillis: Long,
        nowMillis: Long,
    ): List<RingSegment> {
        val dayStart = Dates.startOfDay(viewDateMillis)
        val dayEnd = dayStart + Dates.DAY_MS
        if (dayStart > nowMillis) return emptyList() // future day: nothing yet

        val viewingToday = Dates.isSameDay(viewDateMillis, nowMillis)
        val end = if (viewingToday) minOf(nowMillis, dayEnd) else dayEnd

        val prior = RecordQueries.latestBefore(records, dayStart)
        val dayRecords = RecordQueries.forDay(records, dayStart)

        val times = mutableListOf<Long>()
        val colors = mutableListOf<String?>()
        if (prior != null) {
            times.add(dayStart)
            colors.add(prior.mainColor)
        }
        dayRecords.forEach {
            times.add(it.timestamp)
            colors.add(it.mainColor)
        }

        if (times.isEmpty()) return listOf(RingSegment(dayStart, end, null))

        val segments = mutableListOf<RingSegment>()
        if (times.first() > dayStart) {
            segments.add(RingSegment(dayStart, times.first(), null))
        }
        for (i in times.indices) {
            val start = times[i]
            val segmentEnd = if (i + 1 < times.size) times[i + 1] else end
            if (segmentEnd > start) segments.add(RingSegment(start, segmentEnd, colors[i]))
        }
        return segments
    }
}
