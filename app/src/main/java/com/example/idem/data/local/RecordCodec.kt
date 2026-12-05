package com.example.idem.data.local

import com.example.idem.core.Dates
import com.example.idem.data.model.TimeRecord
import org.json.JSONArray
import org.json.JSONObject

/** JSON <-> [TimeRecord]. Tolerant of older backups (missing fields). */
object RecordCodec {
    fun encode(list: List<TimeRecord>): String = toJson(list).toString()

    /** Returns null when the key was absent or the stored JSON is corrupt. */
    fun parse(raw: String?): List<TimeRecord>? {
        if (raw == null) return null
        return runCatching { fromJson(JSONArray(raw)) }.getOrNull()
    }

    fun toJson(list: List<TimeRecord>): JSONArray = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("id", it.id)
                    .put("mainName", it.mainName)
                    .put("mainColor", it.mainColor)
                    .put("subName", it.subName)
                    .put("subColor", it.subColor)
                    .put("timestamp", it.timestamp)
                    .put("displayTime", it.displayTime),
            )
        }
    }

    fun fromJson(arr: JSONArray?): List<TimeRecord> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ts = o.optLong("timestamp", -1L)
                if (ts < 0) continue
                val rawId = o.optString("id")
                val id = if (rawId.matches(ID_REGEX)) rawId else "legacy-$ts-$i"
                val display = o.optString("displayTime").ifEmpty { Dates.fullDateTime(ts) }
                add(
                    TimeRecord(
                        id = id,
                        mainName = o.optString("mainName"),
                        mainColor = o.optString("mainColor", "#64748b"),
                        subName = o.optString("subName"),
                        subColor = o.optString("subColor"),
                        timestamp = ts,
                        displayTime = display,
                    ),
                )
            }
        }
    }

    private val ID_REGEX = Regex("^[A-Za-z0-9_-]+$")
}
