package com.example.idem.domain

import com.example.idem.core.Dates
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageTest {

    private val day = Dates.fromDate(2026, 11, 5) // 2026-12-05
    private fun at(hour: Int, minute: Int = 0) = Dates.atTime(day, hour, minute)

    // ---------- event stream -> sessions ----------

    @Test
    fun appSwitchClosesThePreviousSession() {
        val sessions = UsageSessions.fromEvents(
            listOf(
                UsageEvent(100, "a", UsageEventType.Foreground),
                UsageEvent(200, "b", UsageEventType.Foreground),
                UsageEvent(300, "b", UsageEventType.Background),
            ),
            queryEnd = 400,
        )
        assertEquals(
            listOf(
                UsageSession("a", 100, 200),
                UsageSession("b", 200, 300),
            ),
            sessions,
        )
    }

    @Test
    fun screenOffEndsTheSession() {
        val sessions = UsageSessions.fromEvents(
            listOf(
                UsageEvent(100, "a", UsageEventType.Foreground),
                UsageEvent(150, type = UsageEventType.ScreenOff),
                UsageEvent(200, "a", UsageEventType.Foreground),
            ),
            queryEnd = 300,
        )
        assertEquals(
            listOf(
                UsageSession("a", 100, 150),
                UsageSession("a", 200, 300),
            ),
            sessions,
        )
    }

    @Test
    fun repeatedForegroundForTheSameAppKeepsOneSession() {
        val sessions = UsageSessions.fromEvents(
            listOf(
                UsageEvent(100, "a", UsageEventType.Foreground),
                UsageEvent(150, "a", UsageEventType.Foreground),
                UsageEvent(200, "a", UsageEventType.Background),
            ),
            queryEnd = 300,
        )
        assertEquals(listOf(UsageSession("a", 100, 200)), sessions)
    }

    @Test
    fun backgroundForAnotherAppIsIgnored() {
        val sessions = UsageSessions.fromEvents(
            listOf(
                UsageEvent(100, "a", UsageEventType.Foreground),
                UsageEvent(150, "b", UsageEventType.Background),
                UsageEvent(200, "a", UsageEventType.Background),
            ),
            queryEnd = 300,
        )
        assertEquals(listOf(UsageSession("a", 100, 200)), sessions)
    }

    // ---------- sessions -> day summary ----------

    @Test
    fun splitsSessionsAcrossHoursAndApps() {
        val summary = UsageAggregator.build(
            dayStartMillis = day,
            dayEndMillis = Dates.addDays(day, 1),
            sessions = listOf(
                UsageSession("a", at(7), at(10)),
                UsageSession("b", at(10), at(12)),
            ),
            labels = mapOf("a" to "Alpha", "b" to "Beta"),
            updatedAt = 123,
        )

        assertEquals("2026-12-05", summary.date)
        assertEquals(5 * 3_600_000L, summary.totalMillis)
        assertEquals(listOf(7, 8, 9, 10, 11).map { 3_600_000L }, (7..11).map { summary.hourlyMillis[it] })
        assertEquals(0L, summary.hourlyMillis[6])
        assertEquals(0L, summary.hourlyMillis[12])

        assertEquals("Alpha", summary.apps[0].label)
        assertEquals(3 * 3_600_000L, summary.apps[0].durationMillis)
        assertEquals("Beta", summary.apps[1].label)
        assertEquals(2 * 3_600_000L, summary.apps[1].durationMillis)
        assertEquals(123L, summary.updatedAt)
    }

    @Test
    fun clipsASessionThatCrossesMidnight() {
        val nextDay = Dates.addDays(day, 1)
        val session = UsageSession("a", at(23), Dates.atTime(nextDay, 1, 0))

        val first = UsageAggregator.build(day, nextDay, listOf(session))
        assertEquals(3_600_000L, first.totalMillis)
        assertEquals(3_600_000L, first.hourlyMillis[23])

        val second = UsageAggregator.build(nextDay, Dates.addDays(day, 2), listOf(session))
        assertEquals(3_600_000L, second.totalMillis)
        assertEquals(3_600_000L, second.hourlyMillis[0])
    }

    @Test
    fun sumsMultipleSessionsForTheSameApp() {
        val summary = UsageAggregator.build(
            dayStartMillis = day,
            dayEndMillis = Dates.addDays(day, 1),
            sessions = listOf(
                UsageSession("a", at(8), at(9)),
                UsageSession("a", at(10), at(11)),
            ),
        )
        assertEquals(2 * 3_600_000L, summary.totalMillis)
        assertEquals(2 * 3_600_000L, summary.apps.single().durationMillis)
        assertEquals(3_600_000L, summary.hourlyMillis[8])
        assertEquals(0L, summary.hourlyMillis[9])
        assertEquals(3_600_000L, summary.hourlyMillis[10])
    }

    @Test
    fun ignoresSessionsEntirelyOutsideTheDay() {
        val summary = UsageAggregator.build(
            dayStartMillis = day,
            dayEndMillis = Dates.addDays(day, 1),
            sessions = listOf(UsageSession("a", Dates.addDays(day, -1), Dates.addDays(day, -1) + 3_600_000L)),
        )
        assertEquals(0L, summary.totalMillis)
        assertEquals(24, summary.hourlyMillis.size)
    }
}
