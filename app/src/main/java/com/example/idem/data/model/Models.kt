package com.example.idem.data.model

/**
 * A label. [parent] is empty for main labels and holds the owning main
 * label's name for sub-labels.
 */
data class Label(val name: String, val color: String, val parent: String = "")

/** Which independent label set an operation targets. */
enum class LabelKind {
    Main,
    Sub,
    WeekCategory,
    /** Habits' own label set, deliberately isolated from Time records. */
    Habit,
}

data class TimeRecord(
    val id: String,
    val mainName: String,
    val mainColor: String,
    val subName: String,
    val subColor: String,
    val timestamp: Long,
    val displayTime: String,
)

/**
 * A Week-calendar event.
 *
 * [categoryName]/[categoryColor] come from the week category ("考试", "课程"…)
 * and only provide colour + grouping; [title] is what the user sees.
 * The persisted JSON still uses the historical `mainName`, `mainColor` and
 * `subName` keys, so changing these property names does not break data.
 */
data class CalendarEvent(
    val id: String,
    val categoryName: String,
    val categoryColor: String,
    val title: String,
    val start: Long,
    val end: Long,
    val location: String = "",
    val remind: Boolean = false,
)

data class DailyTask(
    val id: String,
    val name: String,
    /** Dates ("yyyy-MM-dd") this task was completed on, kept as history. */
    val completedDates: Set<String> = emptySet(),
    /**
     * Date ("yyyy-MM-dd") -> the moment the task was last checked off.
     * Legacy history (before schema 5) only has dates, so those entries may be
     * absent while still being present in [completedDates].
     */
    val completionTimes: Map<String, Long> = emptyMap(),
    /**
     * First day ("yyyy-MM-dd") this task applies to. A task added today must
     * not appear as an unfinished item on earlier days. Empty means a legacy
     * task that is treated as always having existed.
     */
    val createdDate: String = "",
    /** How many times the task should be done on a day. At least 1. */
    val target: Int = 1,
    /**
     * Date ("yyyy-MM-dd") -> completed count for that day. Legacy entries may
     * be absent for days present in [completedDates]; those count as one
     * completion (see `HabitRules.countOn`).
     */
    val counts: Map<String, Int> = emptyMap(),
    /** Name of a label in the isolated habit label set; empty when unlabelled. */
    val labelName: String = "",
)

data class PositiveTask(
    val id: String,
    val name: String,
    val done: Boolean,
    val createTime: Long,
    val finishTime: Long?,
    /** How many times the goal should be completed. At least 1. */
    val target: Int = 1,
    /** Completed count; may exceed [target] so extra effort is still counted. */
    val count: Int = 0,
    /** Name of a label in the isolated habit label set; empty when unlabelled. */
    val labelName: String = "",
)

data class NegativeBehavior(
    val id: String,
    val name: String,
    val records: List<Long>,
    /** Maximum number of records allowed per local day. At least 1. */
    val limit: Int = 1,
    /** Name of a label in the isolated habit label set; empty when unlabelled. */
    val labelName: String = "",
)

/**
 * One app's foreground time within a [UsageDay].
 * [label] is captured when the usage is collected so history still has a
 * readable name after an app is uninstalled.
 */
data class AppUsage(
    val packageName: String,
    val label: String = "",
    val durationMillis: Long = 0,
)

/** Locally stored screen-time summary for one calendar day. */
data class UsageDay(
    /** Canonical padded ISO date ("yyyy-MM-dd"). */
    val date: String,
    val totalMillis: Long = 0,
    /** 24 local-hour buckets; index 0 is 00:00–01:00. */
    val hourlyMillis: List<Long> = List(24) { 0L },
    val apps: List<AppUsage> = emptyList(),
    val updatedAt: Long = 0,
)
