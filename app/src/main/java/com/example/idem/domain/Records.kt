package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.TimeRecord

/** A record together with the span it occupied and its live duration. */
data class RecordSpan(
    val record: TimeRecord,
    val end: Long,
    /** True when no later record exists, so the duration keeps growing. */
    val ongoing: Boolean,
) {
    val durationMillis: Long get() = (end - record.timestamp).coerceAtLeast(0)
}

/**
 * The previous activity carried over midnight into the viewed day.
 *
 * [dayIndex] counts days since the record started (1 = the next day) and
 * [originStart] is the original timestamp, so a span over several days stays
 * labelled with its real year/month/day.
 */
data class ContinuedRecord(
    val record: TimeRecord,
    val originStart: Long,
    val until: Long,
    val dayIndex: Int,
    val ongoing: Boolean,
) {
    val durationMillis: Long get() = (until - originStart).coerceAtLeast(0)
}

sealed interface DayRecordRow {
    data class Actual(val span: RecordSpan) : DayRecordRow
    data class Continued(val continuation: ContinuedRecord) : DayRecordRow
}

/** The record that is happening at the current moment, plus how long it has run. */
data class CurrentActivity(val record: TimeRecord, val elapsedMillis: Long)

/** Read-only queries over records. Pure, so the ring and lists agree. */
object RecordQueries {

    fun forDay(records: List<TimeRecord>, dayStartMillis: Long): List<TimeRecord> {
        val dayEnd = dayStartMillis + Dates.DAY_MS
        return records
            .filter { it.timestamp in dayStartMillis until dayEnd }
            .sortedBy { it.timestamp }
    }

    /** Most recent record at or before [millis], if any. */
    fun latestAtOrBefore(records: List<TimeRecord>, millis: Long): TimeRecord? =
        records.filter { it.timestamp <= millis }.maxByOrNull { it.timestamp }

    /** Most recent record strictly before [millis], if any. */
    fun latestBefore(records: List<TimeRecord>, millis: Long): TimeRecord? =
        records.filter { it.timestamp < millis }.maxByOrNull { it.timestamp }

    /** The activity in progress right now (the latest record at or before now). */
    fun currentActivity(records: List<TimeRecord>, nowMillis: Long): CurrentActivity? {
        val latest = latestAtOrBefore(records, nowMillis) ?: return null
        return CurrentActivity(latest, (nowMillis - latest.timestamp).coerceAtLeast(0))
    }

    fun label(record: TimeRecord): String =
        if (record.subName.isNotEmpty()) "${record.mainName} · ${record.subName}" else record.mainName

    /**
     * Rows shown in a day's log: the records of that day plus one "～" row when
     * an earlier activity crosses midnight into this day. The continuation is
     * derived, never stored, so it cannot pollute the saved history.
     */
    fun rowsForDay(
        records: List<TimeRecord>,
        viewDateMillis: Long,
        nowMillis: Long,
    ): List<DayRecordRow> {
        val dayStart = Dates.startOfDay(viewDateMillis)
        val dayEnd = dayStart + Dates.DAY_MS
        val sorted = records.sortedBy { it.timestamp }
        val rows = mutableListOf<DayRecordRow>()

        // Only days that have actually begun can carry an activity over.
        if (dayStart <= nowMillis) {
            val prior = sorted.lastOrNull { it.timestamp < dayStart }
            if (prior != null) {
                val firstToday = sorted.firstOrNull { it.timestamp >= dayStart }
                val hardEnd = if (Dates.isSameDay(dayStart, nowMillis)) {
                    minOf(nowMillis, dayEnd)
                } else {
                    // A past day is finished; a future day never reaches here.
                    dayEnd
                }
                val until = minOf(firstToday?.timestamp ?: Long.MAX_VALUE, hardEnd)
                if (until > dayStart) {
                    val ongoing = firstToday == null && Dates.isSameDay(dayStart, nowMillis)
                    rows += DayRecordRow.Continued(
                        ContinuedRecord(
                            record = prior,
                            originStart = prior.timestamp,
                            until = until,
                            dayIndex = Dates.daysBetween(prior.timestamp, dayStart).coerceAtLeast(1),
                            ongoing = ongoing,
                        ),
                    )
                }
            }
        }

        val dayRecords = sorted.filter { it.timestamp in dayStart until dayEnd }
        for (i in dayRecords.indices) {
            val record = dayRecords[i]
            val next = sorted.firstOrNull { it.timestamp > record.timestamp }
            val end = next?.timestamp ?: maxOf(record.timestamp, nowMillis)
            rows += DayRecordRow.Actual(
                RecordSpan(
                    record = record,
                    end = maxOf(end, record.timestamp),
                    ongoing = next == null,
                ),
            )
        }
        return rows
    }
}
