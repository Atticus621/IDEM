package com.example.idem.data.local

import com.example.idem.core.Dates
import com.example.idem.data.model.AppInfo
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.Label
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import com.example.idem.data.model.TimeRecord
import com.example.idem.data.model.UsageDay
import org.json.JSONArray
import org.json.JSONObject

/**
 * A fully parsed backup.
 *
 * A null label list means "key missing in the file" (old backup) and the
 * importer should fall back to defaults. A non-null empty list means the user
 * really had no labels and must stay empty.
 */
data class BackupSnapshot(
    val mainLabels: List<Label>?,
    val subLabels: List<Label>?,
    val weekLabels: List<Label>?,
    val records: List<TimeRecord>,
    val events: List<CalendarEvent>,
    val dailyTasks: List<DailyTask>,
    val positiveTasks: List<PositiveTask>,
    val negativeBehaviors: List<NegativeBehavior>,
    val usageDays: List<UsageDay>,
    val habitLabels: List<Label>? = null,
)

class BackupTooNewException(val schema: Int) : Exception(
    "This backup uses data schema $schema, newer than this app (${AppInfo.SCHEMA_VERSION}). Please update the app first.",
)

class BackupFormatException(cause: Throwable? = null) : Exception("Import failed: invalid backup format.", cause)

/** The versioned full-app backup format (`schemaVersion` + `appVersion`). */
object BackupCodec {

    fun encode(
        mainLabels: List<Label>,
        subLabels: List<Label>,
        weekLabels: List<Label>,
        records: List<TimeRecord>,
        events: List<CalendarEvent>,
        dailyTasks: List<DailyTask>,
        positiveTasks: List<PositiveTask>,
        negativeBehaviors: List<NegativeBehavior>,
        usageDays: List<UsageDay>,
        habitLabels: List<Label> = emptyList(),
    ): String = JSONObject()
        .put("schemaVersion", AppInfo.SCHEMA_VERSION)
        .put("appVersion", AppInfo.VERSION)
        .put("mainLabels", LabelCodec.toJson(mainLabels))
        .put("subLabels", LabelCodec.toJson(subLabels))
        .put("weekMainLabels", LabelCodec.toJson(weekLabels))
        .put("habitLabels", LabelCodec.toJson(habitLabels))
        .put("records", RecordCodec.toJson(records))
        .put("calendarEvents", EventCodec.toJson(events))
        .put(
            "dailyTasks",
            JSONObject()
                .put("lastReset", Dates.dateStr(System.currentTimeMillis()))
                .put("tasks", HabitCodec.dailyToJson(dailyTasks)),
        )
        .put("positiveTasks", HabitCodec.positiveToJson(positiveTasks))
        .put("negativeBehaviors", HabitCodec.negativeToJson(negativeBehaviors))
        .put("usageDays", UsageCodec.toJson(usageDays))
        .put("exportTime", Dates.fullDateTime(System.currentTimeMillis()))
        .toString(2)

    /**
     * Parses a backup without touching storage. Callers must apply the
     * resulting snapshot only after this returns successfully, so a malformed
     * file can never leave the app half-imported.
     *
     * Backups without `schemaVersion` are treated as v1.
     */
    fun decode(text: String): BackupSnapshot {
        val data = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw BackupFormatException(e)
        }
        val schema = data.optInt("schemaVersion", 1)
        if (schema > AppInfo.SCHEMA_VERSION) throw BackupTooNewException(schema)

        try {
            return BackupSnapshot(
                mainLabels = if (data.has("mainLabels")) LabelCodec.fromJson(data.optJSONArray("mainLabels")) else null,
                subLabels = if (data.has("subLabels")) LabelCodec.fromJson(data.optJSONArray("subLabels")) else null,
                weekLabels = if (data.has("weekMainLabels")) LabelCodec.fromJson(data.optJSONArray("weekMainLabels")) else null,
                records = RecordCodec.fromJson(data.optJSONArray("records")),
                events = EventCodec.fromJson(data.optJSONArray("calendarEvents")),
                dailyTasks = when (val daily = data.opt("dailyTasks")) {
                    is JSONObject -> HabitCodec.dailyFromJson(daily.optJSONArray("tasks"), daily.optString("lastReset"))
                    is JSONArray -> HabitCodec.dailyFromJson(daily)
                    else -> emptyList()
                },
                positiveTasks = HabitCodec.positiveFromJson(data.optJSONArray("positiveTasks")),
                negativeBehaviors = HabitCodec.negativeFromJson(data.optJSONArray("negativeBehaviors")),
                usageDays = UsageCodec.fromJson(data.optJSONArray("usageDays")),
                habitLabels = if (data.has("habitLabels")) LabelCodec.fromJson(data.optJSONArray("habitLabels")) else null,
            )
        } catch (e: BackupTooNewException) {
            throw e
        } catch (e: Exception) {
            throw BackupFormatException(e)
        }
    }
}
