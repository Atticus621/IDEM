package com.example.idem.data.local

import com.example.idem.core.Dates
import com.example.idem.data.model.AppUsage
import com.example.idem.data.model.UsageDay
import org.json.JSONArray
import org.json.JSONObject

/** JSON <-> locally stored screen-time history. Tolerant of missing fields. */
object UsageCodec {

    fun encode(days: List<UsageDay>): String = toJson(days).toString()

    /** Null when the key was absent or the stored JSON is corrupt. */
    fun parse(raw: String?): List<UsageDay>? {
        if (raw == null) return null
        return runCatching { fromJson(JSONArray(raw)) }.getOrNull()
    }

    fun toJson(days: List<UsageDay>): JSONArray = JSONArray().apply {
        days.forEach { day ->
            val hourly = JSONArray()
            day.hourlyMillis.take(24).forEach { hourly.put(it) }
            val apps = JSONArray()
            day.apps.forEach { app ->
                apps.put(
                    JSONObject()
                        .put("packageName", app.packageName)
                        .put("label", app.label)
                        .put("durationMillis", app.durationMillis),
                )
            }
            put(
                JSONObject()
                    .put("date", day.date)
                    .put("totalMillis", day.totalMillis)
                    .put("hourlyMillis", hourly)
                    .put("apps", apps)
                    .put("updatedAt", day.updatedAt),
            )
        }
    }

    fun fromJson(arr: JSONArray?): List<UsageDay> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val date = Dates.normalizeDateKey(o.optString("date"))
                if (date.isEmpty()) continue

                val hourlyArr = o.optJSONArray("hourlyMillis")
                val hourly = List(24) { h -> hourlyArr?.optLong(h, 0L) ?: 0L }

                val apps = buildList {
                    val appsArr = o.optJSONArray("apps")
                    if (appsArr != null) {
                        for (j in 0 until appsArr.length()) {
                            val app = appsArr.optJSONObject(j) ?: continue
                            val pkg = app.optString("packageName")
                            if (pkg.isEmpty()) continue
                            add(
                                AppUsage(
                                    packageName = pkg,
                                    label = app.optString("label"),
                                    durationMillis = app.optLong("durationMillis", 0L)
                                        .coerceAtLeast(0L),
                                ),
                            )
                        }
                    }
                }

                add(
                    UsageDay(
                        date = date,
                        totalMillis = o.optLong("totalMillis", 0L).coerceAtLeast(0L),
                        hourlyMillis = hourly,
                        apps = apps,
                        updatedAt = o.optLong("updatedAt", 0L),
                    ),
                )
            }
        }
    }
}
