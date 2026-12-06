package com.example.idem.data.service

import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.UsageDay
import com.example.idem.data.platform.UsageStatsGateway
import com.example.idem.domain.UsageAggregator
import com.example.idem.domain.UsageSession

/**
 * Reads system usage events and turns them into the locally stored daily
 * summaries. The system only retains raw events for a limited time, so the
 * caller should refresh regularly; already stored past days are never
 * overwritten with an empty result.
 */
class UsageCollector(
    private val gateway: UsageStatsGateway,
    private val clock: Clock,
) {

    fun hasAccess(): Boolean = gateway.hasAccess()

    /** Collects the most recent [dayCount] days, including today. */
    fun collectRecent(dayCount: Int = 7): List<UsageDay> {
        if (!gateway.hasAccess()) return emptyList()
        val now = clock.now()
        val todayStart = Dates.startOfDay(now)
        val firstDay = Dates.addDays(todayStart, -(dayCount - 1))
        val sessions = gateway.readSessions(Dates.addDays(firstDay, -1), now)

        if (sessions.isEmpty()) {
            // A revoked permission can also surface as an empty read; do not
            // overwrite real history with zeroes in that case.
            if (!gateway.hasAccess()) return emptyList()
            // No events at all: still expose a zeroed "today" so the UI can
            // say 0m rather than "no data".
            val dayEnd = minOf(Dates.addDays(todayStart, 1), now)
            return if (dayEnd > todayStart) {
                listOf(UsageAggregator.build(todayStart, dayEnd, emptyList(), emptyMap(), now))
            } else {
                emptyList()
            }
        }

        val labels = labelMap(sessions)
        return (0 until dayCount).mapNotNull { offset ->
            val dayStart = Dates.addDays(firstDay, offset)
            val dayEnd = minOf(Dates.addDays(dayStart, 1), now)
            if (dayEnd <= dayStart) return@mapNotNull null
            val day = UsageAggregator.build(dayStart, dayEnd, sessions, labels, now)
            // A past day with no events usually means the system no longer
            // retains them; keep whatever history is already stored.
            if (day.totalMillis == 0L && dayStart < todayStart) null else day
        }
    }

    fun collectDay(dateMillis: Long): UsageDay? {
        if (!gateway.hasAccess()) return null
        val now = clock.now()
        val todayStart = Dates.startOfDay(now)
        val dayStart = Dates.startOfDay(dateMillis)
        val dayEnd = minOf(Dates.addDays(dayStart, 1), now)
        if (dayEnd <= dayStart) return null

        val sessions = gateway.readSessions(Dates.addDays(dayStart, -1), dayEnd)
        if (sessions.isEmpty()) {
            if (!gateway.hasAccess()) return null
            return if (dayStart == todayStart) {
                UsageAggregator.build(dayStart, dayEnd, emptyList(), emptyMap(), now)
            } else {
                null
            }
        }

        val day = UsageAggregator.build(dayStart, dayEnd, sessions, labelMap(sessions), now)
        return if (day.totalMillis == 0L && dayStart < todayStart) null else day
    }

    private fun labelMap(sessions: List<UsageSession>): Map<String, String> =
        sessions.asSequence()
            .map { it.packageName }
            .distinct()
            .associateWith { gateway.appLabel(it) }
}
