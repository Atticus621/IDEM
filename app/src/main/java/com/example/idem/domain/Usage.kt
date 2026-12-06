package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.AppUsage
import com.example.idem.data.model.UsageDay

/** A raw foreground/background/screen-off event read from Android. */
enum class UsageEventType { Foreground, Background, ScreenOff }

data class UsageEvent(
    val timestamp: Long,
    /** Empty for screen events. */
    val packageName: String = "",
    val type: UsageEventType,
)

/** A single uninterrupted foreground interval for one app. */
data class UsageSession(
    val packageName: String,
    val start: Long,
    val end: Long,
)

/**
 * Turns Android's event stream into app sessions. Pure so the day/hour
 * aggregation and the edge cases (app switch, screen off, overnight use) are
 * unit-tested without a device.
 */
object UsageSessions {

    fun fromEvents(events: List<UsageEvent>, queryEnd: Long): List<UsageSession> {
        val out = mutableListOf<UsageSession>()
        var currentPackage: String? = null
        var currentStart = 0L

        fun close(at: Long) {
            val pkg = currentPackage ?: return
            if (at > currentStart) out += UsageSession(pkg, currentStart, at)
            currentPackage = null
        }

        events.sortedBy { it.timestamp }.forEach { event ->
            when (event.type) {
                UsageEventType.Foreground -> {
                    if (currentPackage != null && currentPackage != event.packageName) {
                        close(event.timestamp)
                    }
                    if (currentPackage == null && event.packageName.isNotEmpty()) {
                        currentPackage = event.packageName
                        currentStart = event.timestamp
                    }
                }

                UsageEventType.Background -> {
                    if (currentPackage == event.packageName) close(event.timestamp)
                }

                UsageEventType.ScreenOff -> close(event.timestamp)
            }
        }
        close(queryEnd)
        return out
    }
}

/**
 * Clips sessions to one local day, sums per app and splits each session across
 * the 24 hour buckets used by the distribution chart.
 */
object UsageAggregator {
    private const val HOUR_MS = 3_600_000L

    fun build(
        dayStartMillis: Long,
        dayEndMillis: Long,
        sessions: List<UsageSession>,
        labels: Map<String, String> = emptyMap(),
        updatedAt: Long = 0,
    ): UsageDay {
        val hourly = LongArray(24)
        val perApp = mutableMapOf<String, Long>()
        var total = 0L

        sessions.forEach { session ->
            val start = maxOf(session.start, dayStartMillis)
            val end = minOf(session.end, dayEndMillis)
            if (end <= start) return@forEach

            val duration = end - start
            total += duration
            perApp[session.packageName] = (perApp[session.packageName] ?: 0L) + duration

            for (hour in 0..23) {
                val bucketStart = dayStartMillis + hour * HOUR_MS
                val bucketEnd = bucketStart + HOUR_MS
                val overlap = minOf(end, bucketEnd) - maxOf(start, bucketStart)
                if (overlap > 0) hourly[hour] += overlap
            }
        }

        val apps = perApp.entries
            .map { AppUsage(it.key, labels[it.key] ?: "", it.value) }
            .sortedByDescending { it.durationMillis }

        return UsageDay(
            date = Dates.dateStr(dayStartMillis),
            totalMillis = total,
            hourlyMillis = hourly.toList(),
            apps = apps,
            updatedAt = updatedAt,
        )
    }
}
