package com.example.idem.util

import android.content.Context
import android.provider.CalendarContract
import com.example.idem.data.model.CalendarEvent
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * ICS round-trip and reading the Android system calendar. The app's own JSON
 * format is handled by [com.example.idem.data.local.EventCodec].
 */
object Schedule {

    /** A schedule event before it is mapped onto the app's week categories. */
    data class Imported(
        val name: String,
        val category: String,
        val color: String,
        val start: Long,
        val end: Long,
        val location: String = "",
    )

    // ---------- ICS export ----------

    fun toIcs(events: List<CalendarEvent>): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//IDEM//IDEM Calendar//EN\r\n")
        events.forEach { ev ->
            val title = ev.title.ifEmpty { ev.categoryName }
            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:${ev.id}@idem\r\n")
            sb.append("DTSTART:${utc(ev.start)}\r\n")
            sb.append("DTEND:${utc(ev.end)}\r\n")
            sb.append("SUMMARY:${icsEscape(title)}\r\n")
            if (ev.categoryName.isNotEmpty()) sb.append("CATEGORIES:${icsEscape(ev.categoryName)}\r\n")
            if (ev.location.isNotEmpty()) sb.append("LOCATION:${icsEscape(ev.location)}\r\n")
            sb.append("END:VEVENT\r\n")
        }
        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    private fun utc(millis: Long): String {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%04d%02d%02dT%02d%02d%02dZ",
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND),
        )
    }

    private fun icsEscape(s: String): String =
        s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")

    /** Reverses [icsEscape]; exported titles must round-trip losslessly. */
    private fun icsUnescape(s: String): String {
        if (!s.contains('\\')) return s
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    'n', 'N' -> out.append('\n')
                    ',', ';', '\\' -> out.append(s[i + 1])
                    else -> out.append(s[i + 1])
                }
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }

    // ---------- ICS import ----------

    fun parseIcs(text: String): List<Imported> {
        val result = mutableListOf<Imported>()
        val unfolded = text
            .replace("\r\n ", "").replace("\r\n\t", "")
            .replace("\n ", "").replace("\n\t", "")
        val lines = unfolded.split(Regex("\\r?\\n"))

        var inEvent = false
        var start: Long? = null
        var end: Long? = null
        var summary = ""
        var categories = ""
        var location = ""

        for (raw in lines) {
            val idx = raw.indexOf(':')
            if (idx < 0) continue
            val key = raw.substring(0, idx).uppercase(Locale.US).substringBefore(';')
            val value = raw.substring(idx + 1)
            when {
                key == "BEGIN" && value.trim().uppercase(Locale.US) == "VEVENT" -> {
                    inEvent = true
                    start = null; end = null; summary = ""; categories = ""; location = ""
                }
                key == "END" && value.trim().uppercase(Locale.US) == "VEVENT" -> {
                    inEvent = false
                    val s = start
                    if (s != null && s > 0 && summary.isNotEmpty()) {
                        val e = end ?: (s + 3600000L)
                        if (e > s) result.add(Imported(summary, categories, "", s, e, location))
                    }
                }
                inEvent && key == "DTSTART" -> start = parseIcsDate(value)
                inEvent && key == "DTEND" -> end = parseIcsDate(value)
                inEvent && key == "SUMMARY" -> summary = icsUnescape(value.trim())
                inEvent && key == "CATEGORIES" -> categories = icsUnescape(value.trim())
                inEvent && key == "LOCATION" -> location = icsUnescape(value.trim())
            }
        }
        return result
    }

    /** Parses "20261205" (all-day), "20261205T080000" or "20261205T080000Z". */
    private fun parseIcsDate(value: String): Long? {
        val v = value.trim()
        return try {
            if (v.length == 8 && v.all { it.isDigit() }) {
                Calendar.getInstance().apply {
                    clear()
                    set(v.substring(0, 4).toInt(), v.substring(4, 6).toInt() - 1, v.substring(6, 8).toInt(), 0, 0, 0)
                }.timeInMillis
            } else {
                val base = v.removeSuffix("Z")
                if (base.length < 15) return null
                val cal = if (v.endsWith("Z")) {
                    Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                } else {
                    Calendar.getInstance()
                }
                cal.clear()
                cal.set(
                    base.substring(0, 4).toInt(), base.substring(4, 6).toInt() - 1, base.substring(6, 8).toInt(),
                    base.substring(9, 11).toInt(), base.substring(11, 13).toInt(), base.substring(13, 15).toInt(),
                )
                cal.timeInMillis
            }
        } catch (e: Exception) {
            null
        }
    }

    // ---------- system calendar ----------

    /**
     * Reads timed instances from the device calendar provider in
     * [fromMillis]..[toMillis]. Requires READ_CALENDAR; returns empty on error.
     */
    fun readSystemCalendar(context: Context, fromMillis: Long, toMillis: Long): List<Imported> {
        val result = mutableListOf<Imported>()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.EVENT_LOCATION,
        )
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(fromMillis.toString())
            .appendPath(toMillis.toString())
            .build()
        try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                if (titleIdx < 0 || beginIdx < 0 || endIdx < 0) return@use
                while (cursor.moveToNext()) {
                    val title = cursor.getString(titleIdx) ?: ""
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)
                    val location = if (locIdx >= 0) cursor.getString(locIdx) ?: "" else ""
                    if (title.isBlank() || end <= begin) continue
                    result.add(Imported(title, "", "", begin, end, location))
                }
            }
        } catch (e: Exception) {
            // missing permission / provider
        }
        return result
    }
}
