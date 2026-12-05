package com.example.idem.data.service

import com.example.idem.data.local.EventCodec
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.ScheduleRepository
import com.example.idem.util.Schedule
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Schedule import/export. All event mutations go through
 * [ScheduleRepository]; this service only translates external formats.
 */
class ScheduleService(
    private val schedule: ScheduleRepository,
    private val labels: LabelRepository,
) {

    /**
     * Appends events from this app's own JSON (a bare array) or from a full
     * backup object. Returns the imported count, or -1 when the JSON is invalid.
     */
    fun importJson(text: String): Int {
        val arr: JSONArray? = try {
            val trimmed = text.trimStart()
            if (trimmed.startsWith("{")) JSONObject(text).optJSONArray("calendarEvents") else JSONArray(text)
        } catch (e: Exception) {
            return -1
        }
        if (arr == null) return 0
        val parsed = EventCodec.fromJson(arr)
        if (parsed.isEmpty()) return 0
        schedule.addAll(parsed.map { it.copy(id = newId()) })
        return parsed.size
    }

    fun importIcs(text: String): Int = importExternal(Schedule.parseIcs(text))

    /** Maps external events onto the current week categories. */
    fun importExternal(imported: List<Schedule.Imported>): Int {
        if (imported.isEmpty()) return 0
        val events = imported.map { map(it) }
        schedule.addAll(events)
        return events.size
    }

    fun exportJson(): String = EventCodec.toJson(schedule.events.value).toString(2)

    fun exportIcs(): String = Schedule.toIcs(schedule.events.value)

    fun clear() = schedule.clear()

    private fun map(imp: Schedule.Imported): CalendarEvent {
        val category = labels.weekLabels.value.firstOrNull { it.name == imp.category }
        return CalendarEvent(
            id = newId(),
            categoryName = category?.name ?: imp.category.ifEmpty { "导入" },
            categoryColor = category?.color ?: imp.color.ifEmpty { "#94a3b8" },
            title = imp.name,
            start = imp.start,
            end = imp.end,
            location = imp.location,
        )
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
