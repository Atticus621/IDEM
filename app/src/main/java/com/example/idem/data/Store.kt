package com.example.idem.data

import android.content.Context
import com.example.idem.util.Dates
import org.json.JSONArray
import org.json.JSONObject

class Store(val context: Context) {
    private val prefs = context.getSharedPreferences("time_block_store", Context.MODE_PRIVATE)

    init {
        ensureSchema()
    }

    private fun get(key: String): String? = prefs.getString(key, null)
    private fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    // ---------- schema versioning ----------
    /**
     * Records the current data schema on disk. Migration hooks live here:
     * each `stored < n` block can rewrite stored JSON in future releases.
     * All readers below are deliberately tolerant (opt* + defaults) so that
     * adding fields never breaks older data.
     */
    fun ensureSchema() {
        val stored = prefs.getInt(KEY_SCHEMA_VERSION, 0)
        if (stored == AppInfo.SCHEMA_VERSION) return
        // v1 -> v2: no data rewrite needed; readers already accept both shapes.
        // v2 -> v3: sub-labels gain `parent`; labels written without it load
        // with parent = "" and are shown as "Unassigned" in the sub picker,
        // where the user can link them to a main label. Nothing is deleted.
        prefs.edit().putInt(KEY_SCHEMA_VERSION, AppInfo.SCHEMA_VERSION).apply()
    }

    fun schemaVersion(): Int = prefs.getInt(KEY_SCHEMA_VERSION, AppInfo.SCHEMA_VERSION)

    fun clearAll() {
        prefs.edit().clear().apply()
        ensureSchema()
    }

    // ---------- serializers ----------
    fun labelsToJson(list: List<Label>): JSONArray {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("name", it.name)
                    .put("color", it.color)
                    .put("parent", it.parent)
            )
        }
        return arr
    }

    fun recordsToJson(list: List<TimeRecord>): JSONArray {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("mainName", it.mainName)
                    .put("mainColor", it.mainColor)
                    .put("subName", it.subName)
                    .put("subColor", it.subColor)
                    .put("timestamp", it.timestamp)
                    .put("displayTime", it.displayTime)
            )
        }
        return arr
    }

    fun eventsToJson(list: List<CalendarEvent>): JSONArray {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("mainName", it.mainName)
                    .put("mainColor", it.mainColor)
                    .put("subName", it.subName)
                    .put("subColor", it.subColor)
                    .put("start", it.start)
                    .put("end", it.end)
                    .put("location", it.location)
                    .put("remind", it.remind)
            )
        }
        return arr
    }

    fun tasksToJson(list: List<DailyTask>): JSONArray {
        val arr = JSONArray()
        list.forEach {
            val dates = JSONArray()
            it.completedDates.forEach { d -> dates.put(d) }
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("completedDates", dates)
            )
        }
        return arr
    }

    fun positiveToJson(list: List<PositiveTask>): JSONArray {
        val arr = JSONArray()
        list.forEach {
            val o = JSONObject()
                .put("id", it.id)
                .put("name", it.name)
                .put("done", it.done)
                .put("createTime", it.createTime)
            if (it.finishTime != null) o.put("finishTime", it.finishTime) else o.put("finishTime", JSONObject.NULL)
            arr.put(o)
        }
        return arr
    }

    fun negativeToJson(list: List<NegativeBehavior>): JSONArray {
        val arr = JSONArray()
        list.forEach {
            val recs = JSONArray()
            it.records.forEach { r -> recs.put(JSONObject().put("time", r)) }
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("records", recs))
        }
        return arr
    }

    // ---------- parsers ----------
    fun parseLabels(arr: JSONArray?): List<Label> {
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

    fun parseRecords(arr: JSONArray?): List<TimeRecord> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ts = o.optLong("timestamp", -1L)
                if (ts < 0) continue
                val rawId = o.optString("id")
                val id = if (rawId.matches(Regex("^[A-Za-z0-9_-]+$"))) rawId else "legacy-$ts-$i"
                val display = o.optString("displayTime").ifEmpty { Dates.fullDateTime(ts) }
                add(
                    TimeRecord(
                        id = id,
                        mainName = o.optString("mainName"),
                        mainColor = o.optString("mainColor", "#64748b"),
                        subName = o.optString("subName"),
                        subColor = o.optString("subColor"),
                        timestamp = ts,
                        displayTime = display
                    )
                )
            }
        }
    }

    fun parseEvents(arr: JSONArray?): List<CalendarEvent> {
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
                        mainName = o.optString("mainName"),
                        mainColor = o.optString("mainColor", "#64748b"),
                        subName = o.optString("subName"),
                        subColor = o.optString("subColor"),
                        start = start,
                        end = end,
                        location = o.optString("location"),
                        remind = o.optBoolean("remind", false)
                    )
                )
            }
        }
    }

    fun parseTasks(arr: JSONArray?, legacyDoneDate: String = ""): List<DailyTask> {
        if (arr == null) return emptyList()
        val fallbackDate = legacyDoneDate.ifEmpty { Dates.todayStr() }
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isEmpty()) continue
                val dates = buildSet {
                    val completed = o.optJSONArray("completedDates")
                    if (completed != null) {
                        for (k in 0 until completed.length()) {
                            val d = completed.optString(k)
                            if (d.isNotEmpty()) add(d)
                        }
                    } else if (o.optBoolean("done", false)) {
                        // Legacy single-flag task: its `done` state maps to the
                        // last day it was used (or today).
                        add(fallbackDate)
                    }
                }
                add(DailyTask(o.optString("id"), name, dates))
            }
        }
    }

    fun parsePositive(arr: JSONArray?): List<PositiveTask> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isEmpty()) continue
                val ft = if (o.isNull("finishTime")) null else o.optLong("finishTime", 0L)
                add(
                    PositiveTask(
                        id = o.optString("id"),
                        name = name,
                        done = o.optBoolean("done", false),
                        createTime = o.optLong("createTime", 0L),
                        finishTime = if (ft == 0L) null else ft
                    )
                )
            }
        }
    }

    fun parseNegative(arr: JSONArray?): List<NegativeBehavior> {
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
                            // Accept both v2 objects {"time": t} and legacy raw numbers.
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
                add(NegativeBehavior(o.optString("id"), name, records))
            }
        }
    }

    // ---------- load / save ----------
    fun loadMainLabels(): List<Label> = loadLabels("mainLabelList", Defaults.mainLabels)
    fun saveMainLabels(list: List<Label>) = put("mainLabelList", labelsToJson(list).toString())

    fun loadSubLabels(): List<Label> = loadLabels("subLabelList", Defaults.subLabels)
    fun saveSubLabels(list: List<Label>) = put("subLabelList", labelsToJson(list).toString())

    fun loadWeekMainLabels(): List<Label> = loadLabels("weekMainLabelList", Defaults.weekMainLabels)
    fun saveWeekMainLabels(list: List<Label>) = put("weekMainLabelList", labelsToJson(list).toString())

    private fun loadLabels(key: String, fallback: List<Label>): List<Label> {
        val raw = get(key) ?: return fallback
        return try {
            parseLabels(JSONArray(raw)).ifEmpty { fallback }
        } catch (e: Exception) {
            fallback
        }
    }

    fun loadRecords(): List<TimeRecord> {
        val raw = get("timeRecords") ?: return emptyList()
        return try {
            parseRecords(JSONArray(raw))
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveRecords(list: List<TimeRecord>) = put("timeRecords", recordsToJson(list).toString())

    fun loadCalendarEvents(): List<CalendarEvent> {
        val raw = get("calendarEvents") ?: return emptyList()
        return try {
            parseEvents(JSONArray(raw))
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveCalendarEvents(list: List<CalendarEvent>) = put("calendarEvents", eventsToJson(list).toString())

    fun loadDailyTasks(): List<DailyTask> {
        val raw = get("dailyTasks") ?: return emptyList()
        return try {
            val o = JSONObject(raw)
            parseTasks(o.optJSONArray("tasks"), o.optString("lastReset"))
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveDailyTasks(tasks: List<DailyTask>) {
        val o = JSONObject().put("lastReset", Dates.todayStr()).put("tasks", tasksToJson(tasks))
        put("dailyTasks", o.toString())
    }

    fun loadPositiveTasks(): List<PositiveTask> {
        val raw = get("positiveTasks") ?: return emptyList()
        return try {
            parsePositive(JSONArray(raw))
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savePositiveTasks(list: List<PositiveTask>) = put("positiveTasks", positiveToJson(list).toString())

    fun loadNegativeBehaviors(): List<NegativeBehavior> {
        val raw = get("negativeBehaviors") ?: return emptyList()
        return try {
            parseNegative(JSONArray(raw))
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveNegativeBehaviors(list: List<NegativeBehavior>) = put("negativeBehaviors", negativeToJson(list).toString())

    private companion object {
        const val KEY_SCHEMA_VERSION = "schemaVersion"
    }
}
