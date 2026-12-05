package com.example.idem.data

/**
 * A label. [parent] is empty for main labels and holds the owning main
 * label's name for sub-labels.
 */
data class Label(val name: String, val color: String, val parent: String = "")

data class TimeRecord(
    val id: String,
    val mainName: String,
    val mainColor: String,
    val subName: String,
    val subColor: String,
    val timestamp: Long,
    val displayTime: String
)

data class CalendarEvent(
    val id: String,
    val mainName: String,
    val mainColor: String,
    val subName: String,
    val subColor: String,
    val start: Long,
    val end: Long,
    val location: String = "",
    val remind: Boolean = false
)

data class DailyTask(
    val id: String,
    val name: String,
    /** Dates ("yyyy-MM-dd") this task was completed on, kept as history. */
    val completedDates: Set<String> = emptySet()
)

data class PositiveTask(
    val id: String,
    val name: String,
    val done: Boolean,
    val createTime: Long,
    val finishTime: Long?
)

data class NegativeBehavior(
    val id: String,
    val name: String,
    val records: List<Long> // record times
)

/** App + persisted-data version metadata. */
object AppInfo {
    /** Human-facing app version, kept in sync with build.gradle.kts. */
    const val VERSION = "0.4.0"

    /**
     * Current persisted/backup data schema.
     * Increment this whenever the JSON layout changes, and add a migration
     * in Store / AppState.importJson so older backups keep working.
     *
     * History:
     *  1 - initial flat format (labels, records, events, tasks, behaviors)
     *  2 - adds schemaVersion + appVersion to exports, record-id fallback,
     *      tolerant numeric or object negative-behavior records.
     *  3 - sub-labels gain a `parent` field pointing at their main label.
     *      Missing parents load as "" and appear as "Unassigned" so old
     *      data can be linked from the UI without loss.
     *  4 - daily tasks store `completedDates` (per-day history) instead of a
     *      single `done` flag that resets every day.
     */
    const val SCHEMA_VERSION = 4
}

object Defaults {
    val palette = listOf(
        "#ef4444", "#f97316", "#f59e0b", "#eab308", "#84cc16", "#22c55e", "#10b981", "#14b8a6",
        "#06b6d4", "#0ea5e9", "#3b82f6", "#6366f1", "#8b5cf6", "#a855f7", "#d946ef", "#ec4899",
        "#f43f5e", "#a1a1aa", "#737373", "#525252", "#334155", "#888888"
    )

    val mainLabels = listOf(
        Label("Sleep", "#888888"),
        Label("Phone", "#f87171"),
        Label("Study", "#3b82f6"),
        Label("Meals", "#facc15"),
        Label("Exercise", "#22c55e"),
        Label("Rest", "#a78bfa")
    )

    /** Each sub-label belongs to exactly one main label via [Label.parent]. */
    val subLabels = listOf(
        Label("Nap", "#93c5fd", "Sleep"),
        Label("Social", "#fca5a5", "Phone"),
        Label("Videos", "#fca5a5", "Phone"),
        Label("Class", "#93c5fd", "Study"),
        Label("Practice", "#2563eb", "Study"),
        Label("Breakfast", "#fde68a", "Meals"),
        Label("Lunch", "#fde68a", "Meals"),
        Label("Dinner", "#fde68a", "Meals"),
        Label("Gym", "#86efac", "Exercise"),
        Label("Cardio", "#22c55e", "Exercise"),
        Label("Break", "#c4b5fd", "Rest"),
        Label("Walk", "#c4b5fd", "Rest")
    )

    /**
     * Independent label set for the Week calendar. The category (main label)
     * only sets the colour; the event's own name is what gets shown.
     */
    val weekMainLabels = listOf(
        Label("考试", "#ef4444"),
        Label("竞赛", "#f97316"),
        Label("课程", "#3b82f6"),
        Label("实验", "#22c55e")
    )
}
