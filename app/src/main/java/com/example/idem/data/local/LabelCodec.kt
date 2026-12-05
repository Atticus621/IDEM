package com.example.idem.data.local

import com.example.idem.data.model.Label
import org.json.JSONArray
import org.json.JSONObject

/** JSON <-> [Label] for the three independent label sets. */
object LabelCodec {
    fun encode(list: List<Label>): String = toJson(list).toString()

    /** Returns null when the key was absent or the stored JSON is corrupt. */
    fun parse(raw: String?): List<Label>? {
        if (raw == null) return null
        return runCatching { fromJson(JSONArray(raw)) }.getOrNull()
    }

    fun toJson(list: List<Label>): JSONArray = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("name", it.name)
                    .put("color", it.color)
                    .put("parent", it.parent),
            )
        }
    }

    fun fromJson(arr: JSONArray?): List<Label> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isEmpty()) continue
                add(Label(name, o.optString("color", "#64748b"), o.optString("parent", "")))
            }
        }
    }
}
