package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.TimeRecord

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
}
