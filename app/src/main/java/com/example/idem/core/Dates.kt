package com.example.idem.core

import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Date/time helpers used by every layer.
 *
 * These functions are deliberately free of Android and Compose dependencies so
 * they can be unit-tested on the JVM. All dates are local-time based and day
 * boundaries follow the device calendar (not a fixed 24h assumption at the
 * API level, even though the helpers use 24h for arithmetic).
 */
object Dates {
    const val DAY_MS: Long = 24L * 60 * 60 * 1000

    private val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun pad2(n: Int): String = n.toString().padStart(2, '0')

    fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Exclusive end of the local day that contains [millis]. */
    fun endOfDayExclusive(millis: Long): Long = startOfDay(millis) + DAY_MS

    fun addDays(millis: Long, days: Int): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        add(Calendar.DAY_OF_MONTH, days)
    }.timeInMillis

    fun isSameDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    /** Monday-based start of week, at 00:00. */
    fun startOfWeek(millis: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var diff = c.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY
        if (diff < 0) diff += 7
        c.add(Calendar.DAY_OF_MONTH, -diff)
        return c.timeInMillis
    }

    /** First moment (00:00) of the month containing [millis]. */
    fun startOfMonth(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun addMonths(millis: Long, months: Int): Long = Calendar.getInstance().apply {
        timeInMillis = startOfMonth(millis)
        add(Calendar.MONTH, months)
    }.timeInMillis

    fun isSameMonth(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.MONTH) == cb.get(Calendar.MONTH)
    }

    /** "December 2026" (English, matching the rest of the UI). */
    fun monthLabel(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "${MONTH_NAMES[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR)}"
    }

    /** Combines a day with a wall-clock time. */
    fun atTime(dayMillis: Long, hour: Int, minute: Int): Long = Calendar.getInstance().apply {
        timeInMillis = startOfDay(dayMillis)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Builds a local date at 00:00 from a Calendar-style month (0-based). */
    fun fromDate(year: Int, monthZeroBased: Int, day: Int): Long = Calendar.getInstance().apply {
        set(year, monthZeroBased, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun hhmm(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "${pad2(c.get(Calendar.HOUR_OF_DAY))}:${pad2(c.get(Calendar.MINUTE))}"
    }

    fun dateStr(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "${c.get(Calendar.YEAR)}-${pad2(c.get(Calendar.MONTH) + 1)}-${pad2(c.get(Calendar.DAY_OF_MONTH))}"
    }

    /**
     * Normalizes legacy unpadded date keys ("2026-12-5") to the canonical
     * padded form ("2026-12-05"). Old daily-task history used the unpadded
     * form, which made completion checks fail for single-digit days.
     */
    fun normalizeDateKey(raw: String): String {
        val parts = raw.trim().split('-')
        if (parts.size != 3) return raw.trim()
        val year = parts[0].toIntOrNull() ?: return raw.trim()
        val month = parts[1].toIntOrNull() ?: return raw.trim()
        val day = parts[2].toIntOrNull() ?: return raw.trim()
        if (month !in 1..12 || day !in 1..31) return raw.trim()
        return "$year-${pad2(month)}-${pad2(day)}"
    }

    fun dayOfMonth(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_MONTH)

    fun monthDay(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.DAY_OF_MONTH)}"
    }

    fun fullDateTime(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "${c.get(Calendar.YEAR)}/${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.DAY_OF_MONTH)} " +
            "${pad2(c.get(Calendar.HOUR_OF_DAY))}:${pad2(c.get(Calendar.MINUTE))}:${pad2(c.get(Calendar.SECOND))}"
    }

    /** "2026-12-05 23:00" — year/month/day kept explicit for cross-day spans. */
    fun dateTimeMinute(millis: Long): String = "${dateStr(millis)} ${hhmm(millis)}"

    /** Whole days between the local dates containing [earlier] and [later]. */
    fun daysBetween(earlier: Long, later: Long): Int {
        val diff = startOfDay(later) - startOfDay(earlier)
        // Rounding tolerates 23h/25h DST days.
        return (diff / DAY_MS.toDouble()).roundToInt()
    }

    /** Compact human duration: "3h 12m", "2d 4h", "45m", "<1m". */
    fun durationText(millis: Long): String {
        val safe = millis.coerceAtLeast(0)
        val totalMinutes = safe / 60_000
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60
        return when {
            days > 0 && hours > 0 -> "${days}d ${hours}h"
            days > 0 -> "${days}d"
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            totalMinutes > 0 -> "${minutes}m"
            safe > 0 -> "<1m"
            else -> "0m"
        }
    }

    /** 0 = Monday … 6 = Sunday. */
    fun mondayIndex(millis: Long): Int {
        val dow = Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_WEEK)
        return (dow + 5) % 7
    }
}
