package com.example.idem.data.local

import com.example.idem.data.model.CalendarEvent
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON <-> [CalendarEvent].
 *
 * The on-disk/backup keys are the historical `mainName` / `mainColor` /
 * `subName`; only the Kotlin model was renamed to the clearer
 * `categoryName` / `categoryColor` / `title`.
 */
object EventCodec {
    fun encode(list: List<CalendarEvent>): String = toJson(list).toString()

    /** Returns null when the key was absent or the stored JSON is corrupt. */
    fun parse(raw: String?): List<CalendarEvent>? {
        if (raw == null) return null
        return runCatching { fromJson(JSONArray(raw)) }.getOrNull()
    }

    fun toJson(list: List<CalendarEvent>): JSONArray = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("id", it.id)
                    .put("mainName", it.categoryName)
                    .put("mainColor", it.categoryColor)
                    .put("subName", it.title)
                    .put("subColor", "")
                    .put("start", it.start)
                    .put("end", it.end)
                    .put("location", it.location)
                    .put("remind", it.remind),
            )
        }
    }

    fun fromJson(arr: JSONArray?): List<CalendarEvent> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val start = o.optLong("start", -1L)
                val end = o.optLong("end", -1L)
                if (start < 0 || end < 0 || end <= start) continue
                val rawId = o.optString("id")
                val id = if (rawId.isNotEmpty()) rawId else "legacy-event-$start-$i"
                add(
                    CalendarEvent(
                        id = id,
                        categoryName = o.optString("mainName"),
                        categoryColor = o.optString("mainColor", "#64748b"),
                        title = o.optString("subName"),
                        start = start,
                        end = end,
                        location = o.optString("location"),
                        remind = o.optBoolean("remind", false),
                    ),
                )
            }
        }
    }
}
