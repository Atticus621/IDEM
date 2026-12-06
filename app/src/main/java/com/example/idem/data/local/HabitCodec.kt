package com.example.idem.data.local

import com.example.idem.core.Dates
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import org.json.JSONArray
import org.json.JSONObject

/** JSON <-> the three habit data types. */
object HabitCodec {

    // ---------- daily tasks ----------

    fun encodeDaily(tasks: List<DailyTask>, lastReset: String): String =
        JSONObject().put("lastReset", lastReset).put("tasks", dailyToJson(tasks)).toString()

    /** Accepts the canonical `{lastReset, tasks}` object and legacy arrays. */
    fun parseDaily(raw: String?): List<DailyTask>? {
        if (raw == null) return null
        return runCatching {
            val trimmed = raw.trimStart()
            if (trimmed.startsWith("{")) {
                val o = JSONObject(raw)
                dailyFromJson(o.optJSONArray("tasks"), o.optString("lastReset"))
            } else {
                dailyFromJson(JSONArray(raw))
            }
        }.getOrNull()
    }

    fun dailyToJson(list: List<DailyTask>): JSONArray = JSONArray().apply {
        list.forEach {
            val dates = JSONArray()
            it.completedDates.forEach { d -> dates.put(d) }
            val times = JSONObject()
            it.completionTimes.forEach { (date, millis) ->
                times.put(Dates.normalizeDateKey(date), millis)
            }
            val counts = JSONObject()
            it.counts.forEach { (date, count) ->
                counts.put(Dates.normalizeDateKey(date), count)
            }
            put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("completedDates", dates)
                    .put("completionTimes", times)
                    .put("createdDate", it.createdDate)
                    .put("target", it.target.coerceAtLeast(1))
                    .put("counts", counts)
                    .put("labelName", it.labelName),
            )
        }
    }

    fun dailyFromJson(arr: JSONArray?, legacyDoneDate: String = ""): List<DailyTask> {
        if (arr == null) return emptyList()
        val fallbackDate = Dates.normalizeDateKey(legacyDoneDate.ifEmpty { Dates.dateStr(System.currentTimeMillis()) })
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isEmpty()) continue
                val completionTimes = buildMap {
                    val times = o.optJSONObject("completionTimes")
                    if (times != null) {
                        val keys = times.keys()
                        while (keys.hasNext()) {
                            val rawKey = keys.next()
                            val millis = times.optLong(rawKey, -1L)
                            val date = Dates.normalizeDateKey(rawKey)
                            if (date.isNotEmpty() && millis >= 0) put(date, millis)
                        }
                    }
                }
                val counts = buildMap {
                    val stored = o.optJSONObject("counts")
                    if (stored != null) {
                        val keys = stored.keys()
                        while (keys.hasNext()) {
                            val rawKey = keys.next()
                            val date = Dates.normalizeDateKey(rawKey)
                            val count = stored.optInt(rawKey, 0)
                            if (date.isNotEmpty() && count > 0) put(date, count)
                        }
                    }
                }
                val dates = buildSet {
                    val completed = o.optJSONArray("completedDates")
                    if (completed != null) {
                        for (k in 0 until completed.length()) {
                            val d = completed.optString(k)
                            if (d.isNotEmpty()) add(Dates.normalizeDateKey(d))
                        }
                    } else if (completionTimes.isEmpty() && o.optBoolean("done", false)) {
                        // Legacy single-flag task: map its `done` state to the
                        // last day it was used (or today).
                        add(fallbackDate)
                    }
                    // Timestamps and counts are authoritative if a date list is missing.
                    addAll(completionTimes.keys)
                    addAll(counts.keys)
                }
                add(
                    DailyTask(
                        id = o.optString("id"),
                        name = name,
                        completedDates = dates,
                        completionTimes = completionTimes,
                        // Missing in older backups: keep it empty so the task
                        // stays visible on past days (no data is hidden).
                        createdDate = Dates.normalizeDateKey(o.optString("createdDate")),
                        target = o.optInt("target", 1).coerceAtLeast(1),
                        counts = counts,
                        labelName = o.optString("labelName"),
                    ),
                )
            }
        }
    }

    // ---------- positive tasks ----------

    fun encodePositive(list: List<PositiveTask>): String = positiveToJson(list).toString()

    fun parsePositive(raw: String?): List<PositiveTask>? {
        if (raw == null) return null
        return runCatching { positiveFromJson(JSONArray(raw)) }.getOrNull()
    }

    fun positiveToJson(list: List<PositiveTask>): JSONArray = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("done", it.done)
                    .put("createTime", it.createTime)
                    .put("finishTime", it.finishTime ?: JSONObject.NULL)
                    .put("target", it.target.coerceAtLeast(1))
                    .put("count", it.count)
                    .put("labelName", it.labelName),
            )
        }
    }

    fun positiveFromJson(arr: JSONArray?): List<PositiveTask> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isEmpty()) continue
                val ft = if (o.isNull("finishTime")) null else o.optLong("finishTime", 0L)
                val target = o.optInt("target", 1).coerceAtLeast(1)
                val legacyDone = o.optBoolean("done", false)
                val count = if (o.has("count")) {
                    o.optInt("count", 0).coerceAtLeast(0)
                } else if (legacyDone) {
                    target
                } else {
                    0
                }
                add(
                    PositiveTask(
                        id = o.optString("id"),
                        name = name,
                        done = legacyDone || count >= target,
                        createTime = o.optLong("createTime", 0L),
                        finishTime = if (ft == 0L) null else ft,
                        target = target,
                        count = count,
                        labelName = o.optString("labelName"),
                    ),
                )
            }
        }
    }

    // ---------- negative behaviors ----------

    fun encodeNegative(list: List<NegativeBehavior>): String = negativeToJson(list).toString()

    fun parseNegative(raw: String?): List<NegativeBehavior>? {
        if (raw == null) return null
        return runCatching { negativeFromJson(JSONArray(raw)) }.getOrNull()
    }

    fun negativeToJson(list: List<NegativeBehavior>): JSONArray = JSONArray().apply {
        list.forEach {
            val recs = JSONArray()
            it.records.forEach { r -> recs.put(JSONObject().put("time", r)) }
            put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("records", recs)
                    .put("limit", it.limit.coerceAtLeast(1))
                    .put("labelName", it.labelName),
            )
        }
    }

    fun negativeFromJson(arr: JSONArray?): List<NegativeBehavior> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isEmpty()) continue
                val recsArr = o.optJSONArray("records")
                val records = buildList {
                    if (recsArr != null) {
                        for (j in 0 until recsArr.length()) {
                            // Accept both v2 objects {"time": t} and raw numbers.
                            when (val r = recsArr.opt(j)) {
                                is JSONObject -> {
                                    val t = r.optLong("time", -1L)
                                    if (t >= 0) add(t)
                                }
                                is Number -> add(r.toLong())
                            }
                        }
                    }
                }
                add(
                    NegativeBehavior(
                        id = o.optString("id"),
                        name = name,
                        records = records,
                        limit = o.optInt("limit", 1).coerceAtLeast(1),
                        labelName = o.optString("labelName"),
                    ),
                )
            }
        }
    }
}
