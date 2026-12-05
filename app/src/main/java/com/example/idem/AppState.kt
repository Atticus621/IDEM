package com.example.idem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.idem.data.AppInfo
import com.example.idem.data.CalendarEvent
import com.example.idem.data.DailyTask
import com.example.idem.data.Defaults
import com.example.idem.data.Label
import com.example.idem.data.NegativeBehavior
import com.example.idem.data.PositiveTask
import com.example.idem.data.Store
import com.example.idem.data.TimeRecord
import com.example.idem.util.Dates
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

class AppState(val store: Store) {

    // ---------- persisted data ----------
    var mainLabels by mutableStateOf(store.loadMainLabels()); private set
    var subLabels by mutableStateOf(store.loadSubLabels()); private set
    var records by mutableStateOf(store.loadRecords()); private set
    var calendarEvents by mutableStateOf(store.loadCalendarEvents()); private set
    var dailyTasks by mutableStateOf(store.loadDailyTasks()); private set
    var positiveTasks by mutableStateOf(store.loadPositiveTasks()); private set
    var negativeBehaviors by mutableStateOf(store.loadNegativeBehaviors()); private set

    // ---------- ui state ----------
    var selectedTab by mutableStateOf(0)
    var viewDateMillis by mutableStateOf(Dates.startOfDay(System.currentTimeMillis()))
    var calendarStartMillis by mutableStateOf(Dates.startOfWeek(System.currentTimeMillis()))
    var nowMillis by mutableStateOf(System.currentTimeMillis())

    var showSettings by mutableStateOf(false)
    var showRecordModal by mutableStateOf(false)
    var calendarMode by mutableStateOf(false)
    var pendingCalendarStart: Long? by mutableStateOf(null)
    var selectedMain: Label? by mutableStateOf(null)
    var selectedSub: Label? by mutableStateOf(null)

    var showLabelPicker by mutableStateOf(false)
    var labelPickerType by mutableStateOf("main")

    // Editing an existing record's timestamp.
    var editingRecordId by mutableStateOf<String?>(null)
    var showEditRecordModal by mutableStateOf(false)

    var confirmMessage by mutableStateOf<String?>(null)
    var confirmAction by mutableStateOf<(() -> Unit)?>(null)
    var alertMessage by mutableStateOf<String?>(null)

    fun askConfirm(message: String, action: () -> Unit) {
        confirmMessage = message
        confirmAction = action
    }

    fun alert(message: String) {
        alertMessage = message
    }

    private fun genId(): String = UUID.randomUUID().toString()

    // ---------- labels ----------
    private fun labelList(type: String): List<Label> = if (type == "main") mainLabels else subLabels

    private fun saveLabelList(type: String, list: List<Label>) {
        if (type == "main") {
            mainLabels = list
            store.saveMainLabels(list)
        } else {
            subLabels = list
            store.saveSubLabels(list)
        }
    }

    /** Sub-labels that belong to [main]. */
    fun subLabelsFor(main: Label?): List<Label> =
        if (main == null) emptyList() else subLabels.filter { it.parent == main.name }

    /** Legacy sub-labels saved before parents existed (schema < 3). */
    fun unassignedSubLabels(): List<Label> = subLabels.filter { it.parent.isEmpty() }

    fun selectMain(label: Label) {
        // A sub-label is only valid for one main label; clear a mismatched one.
        if (selectedMain?.name != label.name) selectedSub = null
        selectedMain = label
    }

    fun selectSub(label: Label) {
        val main = selectedMain
        if (main == null) {
            alert("Choose a main label first.")
            return
        }
        if (label.parent.isNotEmpty() && label.parent != main.name) return

        // Adopt a legacy unassigned sub-label into the current main.
        if (label.parent.isEmpty()) {
            subLabels = subLabels.map {
                if (it.name == label.name && it.parent.isEmpty()) it.copy(parent = main.name) else it
            }
            store.saveSubLabels(subLabels)
        }
        selectedSub = label.copy(parent = main.name)
    }

    fun addLabel(type: String, name: String, color: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "Name can't be empty."
        val list = labelList(type)
        val parent = if (type == "sub") selectedMain?.name ?: "" else ""
        if (type == "sub" && parent.isEmpty()) return "Choose a main label first."
        // Sub-label names only need to be unique within their main label.
        val siblings = if (type == "main") list else list.filter { it.parent == parent }
        if (siblings.any { it.name.trim().lowercase() == trimmed.lowercase() }) return "That label name already exists."
        saveLabelList(type, list + Label(trimmed, color, parent))
        return null
    }

    fun renameLabel(type: String, index: Int, newName: String): String? {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return "Label name can't be empty."
        val list = labelList(type).toMutableList()
        if (index !in list.indices) return null
        val old = list[index]
        val siblings = if (type == "main") {
            list.filterIndexed { i, _ -> i != index }
        } else {
            list.filterIndexed { i, it -> i != index && it.parent == old.parent }
        }
        if (siblings.any { it.name.trim().lowercase() == trimmed.lowercase() }) {
            return "That label name already exists."
        }
        list[index] = old.copy(name = trimmed)
        saveLabelList(type, list)

        if (type == "main" && selectedMain?.name == old.name) {
            selectedMain = selectedMain?.copy(name = trimmed)
            // Keep every child's parent pointer in sync with the renamed main.
            subLabels = subLabels.map { if (it.parent == old.name) it.copy(parent = trimmed) else it }
            store.saveSubLabels(subLabels)
            if (selectedSub?.parent == old.name) selectedSub = selectedSub?.copy(parent = trimmed)
        }
        if (type == "sub" && selectedSub == old) selectedSub = selectedSub?.copy(name = trimmed)
        return null
    }

    fun setLabelColor(type: String, index: Int, color: String) {
        val list = labelList(type).toMutableList()
        if (index !in list.indices) return
        val old = list[index]
        list[index] = old.copy(color = color)
        saveLabelList(type, list)
        if (type == "main" && selectedMain?.name == old.name) selectedMain = selectedMain?.copy(color = color)
        if (type == "sub" && selectedSub == old) selectedSub = selectedSub?.copy(color = color)
    }

    fun deleteLabel(type: String, index: Int) {
        val list = labelList(type).toMutableList()
        if (index !in list.indices) return
        val removed = list[index]
        list.removeAt(index)
        saveLabelList(type, list)
        if (type == "main" && selectedMain?.name == removed.name) selectedMain = null
        if (type == "sub" && selectedSub == removed) selectedSub = null
        // Deleting a main label keeps its sub-labels, but detaches them so they
        // appear as "Unassigned" instead of vanishing.
        if (type == "main") {
            subLabels = subLabels.map { if (it.parent == removed.name) it.copy(parent = "") else it }
            store.saveSubLabels(subLabels)
            if (selectedSub?.parent == removed.name) selectedSub = null
        }
    }

    // ---------- records / calendar ----------
    fun openRecordModal() {
        calendarMode = false
        pendingCalendarStart = null
        showRecordModal = true
    }

    fun openCalendarEventModal(startMillis: Long) {
        calendarMode = true
        pendingCalendarStart = startMillis
        selectedMain = null
        selectedSub = null
        showRecordModal = true
    }

    fun saveRecord(hourText: String, minuteText: String, durationMin: Int): String? {
        val main = selectedMain ?: return "Please choose a main label first."
        // Never attach a sub-label that belongs to a different main label.
        val sub = selectedSub?.takeIf { it.parent == main.name }
        val hasHour = hourText.isNotBlank()
        val hasMinute = minuteText.isNotBlank()
        if (hasHour != hasMinute) return "Fill in both hour and minute, or leave both empty to use the current time."

        val recDate: Long
        if (hasHour && hasMinute) {
            val h = hourText.toIntOrNull()
            val m = minuteText.toIntOrNull()
            if (h == null || m == null || h !in 0..23 || m !in 0..59) {
                return "Invalid time: hour 00–23, minute 00–59."
            }
            val base = if (calendarMode) (pendingCalendarStart ?: viewDateMillis) else viewDateMillis
            val c = Calendar.getInstance().apply {
                timeInMillis = base
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            recDate = c.timeInMillis
        } else {
            val now = System.currentTimeMillis()
            val viewingToday = Dates.isSameDay(viewDateMillis, now)
            recDate = when {
                calendarMode -> pendingCalendarStart ?: now
                viewingToday -> now
                else -> {
                    val nowCal = Calendar.getInstance()
                    Calendar.getInstance().apply {
                        timeInMillis = viewDateMillis
                        set(Calendar.HOUR_OF_DAY, nowCal.get(Calendar.HOUR_OF_DAY))
                        set(Calendar.MINUTE, nowCal.get(Calendar.MINUTE))
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
            }
        }

        if (calendarMode) {
            val duration = if (durationMin > 0) durationMin else 50
            val ev = CalendarEvent(
                id = genId(),
                mainName = main.name,
                mainColor = main.color,
                subName = sub?.name ?: "",
                subColor = sub?.color ?: "",
                start = recDate,
                end = recDate + duration * 60000L
            )
            calendarEvents = calendarEvents + ev
            store.saveCalendarEvents(calendarEvents)
            selectedMain = null
            selectedSub = null
            showRecordModal = false
            return null
        }

        val rec = TimeRecord(
            id = genId(),
            mainName = main.name,
            mainColor = main.color,
            subName = sub?.name ?: "",
            subColor = sub?.color ?: "",
            timestamp = recDate,
            displayTime = Dates.fullDateTime(recDate)
        )
        records = records + rec
        store.saveRecords(records)
        selectedMain = null
        selectedSub = null
        showRecordModal = false
        return null
    }

    fun deleteRecord(id: String) {
        records = records.filterNot { it.id == id || (it.id.isEmpty() && it.timestamp.toString() == id) }
        store.saveRecords(records)
    }

    // ---------- edit existing record ----------
    fun editingRecord(): TimeRecord? = records.firstOrNull { it.id == editingRecordId }

    fun openEditRecord(id: String) {
        editingRecordId = id
        showEditRecordModal = true
    }

    fun closeEditRecord() {
        showEditRecordModal = false
        editingRecordId = null
    }

    /**
     * Update every editable field of a record: date + time, main/sub label and
     * the segment colour. Returns an error message on failure, or null on
     * success (and closes the editor).
     */
    fun updateRecord(
        dateMillis: Long,
        hourText: String,
        minuteText: String,
        mainName: String,
        mainColor: String,
        subName: String,
        subColor: String
    ): String? {
        val id = editingRecordId ?: return "No record selected."
        if (records.none { it.id == id }) return "Record not found."
        val trimmedMain = mainName.trim()
        if (trimmedMain.isEmpty()) return "Please choose a main label."
        val h = hourText.toIntOrNull()
        val m = minuteText.toIntOrNull()
        if (h == null || m == null || h !in 0..23 || m !in 0..59) {
            return "Invalid time: hour 00–23, minute 00–59."
        }
        val c = Calendar.getInstance().apply {
            timeInMillis = Dates.startOfDay(dateMillis)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val newTs = c.timeInMillis
        records = records.map {
            if (it.id == id) {
                it.copy(
                    timestamp = newTs,
                    displayTime = Dates.fullDateTime(newTs),
                    mainName = trimmedMain,
                    mainColor = mainColor,
                    subName = subName.trim(),
                    subColor = subColor
                )
            } else {
                it
            }
        }.sortedBy { it.timestamp }
        store.saveRecords(records)
        closeEditRecord()
        return null
    }

    fun todayLogs(): List<TimeRecord> {
        val start = Dates.startOfDay(viewDateMillis)
        val end = start + 24 * 60 * 60 * 1000L - 1
        return records.filter { it.timestamp in start..end }.sortedBy { it.timestamp }
    }

    fun deleteCalendarEvent(id: String) {
        calendarEvents = calendarEvents.filterNot { it.id == id }
        store.saveCalendarEvents(calendarEvents)
    }

    fun changeWeek(offset: Int) {
        calendarStartMillis = Dates.addDays(calendarStartMillis, offset * 7)
    }

    fun goThisWeek() {
        calendarStartMillis = Dates.startOfWeek(System.currentTimeMillis())
    }

    // ---------- date navigation ----------
    fun prevDay() {
        viewDateMillis = Dates.addDays(viewDateMillis, -1)
    }

    fun nextDay() {
        viewDateMillis = Dates.addDays(viewDateMillis, 1)
    }

    fun setViewDate(year: Int, month: Int, day: Int) {
        viewDateMillis = Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /** Jump the week view to the week containing the picked date. */
    fun setCalendarWeekFromDate(year: Int, month: Int, day: Int) {
        val millis = Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        calendarStartMillis = Dates.startOfWeek(millis)
    }

    // ---------- daily tasks ----------
    fun addDailyTask(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        dailyTasks = dailyTasks + DailyTask(genId(), n)
        store.saveDailyTasks(dailyTasks)
    }

    fun toggleDaily(id: String) {
        val today = Dates.todayStr()
        dailyTasks = dailyTasks.map {
            if (it.id == id) {
                val dates = if (today in it.completedDates) it.completedDates - today else it.completedDates + today
                it.copy(completedDates = dates)
            } else {
                it
            }
        }
        store.saveDailyTasks(dailyTasks)
    }

    fun delDaily(id: String) {
        dailyTasks = dailyTasks.filterNot { it.id == id }
        store.saveDailyTasks(dailyTasks)
    }

    // ---------- positive tasks ----------
    fun addPositive(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        positiveTasks = positiveTasks + PositiveTask(genId(), n, false, System.currentTimeMillis(), null)
        store.savePositiveTasks(positiveTasks)
    }

    fun togglePositive(id: String) {
        positiveTasks = positiveTasks.map {
            if (it.id == id) {
                it.copy(done = !it.done, finishTime = if (!it.done) System.currentTimeMillis() else null)
            } else {
                it
            }
        }
        store.savePositiveTasks(positiveTasks)
    }

    fun delPositive(id: String) {
        positiveTasks = positiveTasks.filterNot { it.id == id }
        store.savePositiveTasks(positiveTasks)
    }

    // ---------- negative behaviors ----------
    fun addNegative(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        negativeBehaviors = negativeBehaviors + NegativeBehavior(genId(), n, emptyList())
        store.saveNegativeBehaviors(negativeBehaviors)
    }

    fun addNegativeRecord(id: String) {
        negativeBehaviors = negativeBehaviors.map {
            if (it.id == id) it.copy(records = it.records + System.currentTimeMillis()) else it
        }
        store.saveNegativeBehaviors(negativeBehaviors)
    }

    fun undoNegativeRecord(id: String) {
        negativeBehaviors = negativeBehaviors.map {
            if (it.id == id && it.records.isNotEmpty()) it.copy(records = it.records.dropLast(1)) else it
        }
        store.saveNegativeBehaviors(negativeBehaviors)
    }

    fun delNegative(id: String) {
        negativeBehaviors = negativeBehaviors.filterNot { it.id == id }
        store.saveNegativeBehaviors(negativeBehaviors)
    }

    // ---------- settings ----------
    fun clearAll() {
        mainLabels = Defaults.mainLabels
        subLabels = Defaults.subLabels
        records = emptyList()
        calendarEvents = emptyList()
        dailyTasks = emptyList()
        positiveTasks = emptyList()
        negativeBehaviors = emptyList()
        store.clearAll()
        selectedMain = null
        selectedSub = null
    }

    fun exportJson(): String {
        val o = JSONObject()
        o.put("schemaVersion", AppInfo.SCHEMA_VERSION)
        o.put("appVersion", AppInfo.VERSION)
        o.put("mainLabels", store.labelsToJson(mainLabels))
        o.put("subLabels", store.labelsToJson(subLabels))
        o.put("records", store.recordsToJson(records))
        o.put("calendarEvents", store.eventsToJson(calendarEvents))
        o.put("dailyTasks", JSONObject().put("lastReset", Dates.todayStr()).put("tasks", store.tasksToJson(dailyTasks)))
        o.put("positiveTasks", store.positiveToJson(positiveTasks))
        o.put("negativeBehaviors", store.negativeToJson(negativeBehaviors))
        o.put("exportTime", Dates.fullDateTime(System.currentTimeMillis()))
        return o.toString(2)
    }

    /**
     * Imports a backup. Backups without `schemaVersion` are treated as v1.
     * Readers are tolerant of missing/extra fields, so old and new backups
     * both load; a backup from a *newer* schema is rejected instead of being
     * silently mis-read.
     */
    fun importJson(text: String): String? {
        return try {
            val data = JSONObject(text)
            val schema = data.optInt("schemaVersion", 1)
            if (schema > AppInfo.SCHEMA_VERSION) {
                return "This backup uses data schema $schema, newer than this app (${AppInfo.SCHEMA_VERSION}). Please update the app first."
            }

            val mainArr = data.optJSONArray("mainLabels")
            val subArr = data.optJSONArray("subLabels")
            val recsArr = data.optJSONArray("records")
            val eventsArr = data.optJSONArray("calendarEvents")
            val daily = data.opt("dailyTasks")
            val posArr = data.optJSONArray("positiveTasks")
            val negArr = data.optJSONArray("negativeBehaviors")

            val m = store.parseLabels(mainArr)
            val s = store.parseLabels(subArr)
            mainLabels = m.ifEmpty { Defaults.mainLabels }
            subLabels = s.ifEmpty { Defaults.subLabels }
            records = store.parseRecords(recsArr)
            calendarEvents = store.parseEvents(eventsArr)

            val importedDaily: List<DailyTask>? = when (daily) {
                is JSONObject -> store.parseTasks(daily.optJSONArray("tasks"), daily.optString("lastReset"))
                is JSONArray -> store.parseTasks(daily)
                else -> null
            }
            if (importedDaily != null) {
                dailyTasks = importedDaily
            }
            positiveTasks = store.parsePositive(posArr)
            negativeBehaviors = store.parseNegative(negArr)

            store.saveMainLabels(mainLabels)
            store.saveSubLabels(subLabels)
            store.saveRecords(records)
            store.saveCalendarEvents(calendarEvents)
            store.saveDailyTasks(dailyTasks)
            store.savePositiveTasks(positiveTasks)
            store.saveNegativeBehaviors(negativeBehaviors)
            store.ensureSchema()
            selectedMain = null
            selectedSub = null
            null
        } catch (e: Exception) {
            "Import failed: " + (e.message ?: "invalid format")
        }
    }
}
