package com.example.idem.data.model

/** App + persisted-data version metadata. */
object AppInfo {
    /** Human-facing app version, kept in sync with build.gradle.kts. */
    const val VERSION = "0.10.0"

    /**
     * Current persisted/backup data schema.
     * Increment whenever the JSON layout changes, and add a migration in
     * `data/local/StoreSchema.kt` so older data keeps working.
     *
     * History:
     *  1 - initial flat format (labels, records, events, tasks, behaviors)
     *  2 - adds schemaVersion + appVersion to exports, record-id fallback,
     *      tolerant numeric or object negative-behavior records.
     *  3 - sub-labels gain a `parent` field pointing at their main label.
     *  4 - daily tasks store `completedDates` (per-day history) instead of a
     *      single `done` flag that resets every day.
     *  5 - daily tasks also store `completionTimes` (date -> timestamp), and
     *      positive tasks display their existing `createTime`. Legacy dates
     *      without a timestamp still load.
     *  6 - daily tasks store `createdDate`, so a task added today is not shown
     *      as unfinished on earlier days. Missing on legacy data -> always on.
     *  7 - adds locally stored screen-time history (`usageDays`). Older data
     *      and backups simply load with no usage history.
     *  8 - habits gain target counts / daily limits and their own label set
     *      (`habitLabels`). Missing fields default to one and no label, so
     *      older data and backups load unchanged.
     */
    const val SCHEMA_VERSION = 8
}

/**
 * Built-in sample data. These are only used the first time the app runs (or
 * when the user explicitly restores defaults); an intentionally emptied label
 * list stays empty across restarts.
 */
object Defaults {
    val palette = listOf(
        "#ef4444", "#f97316", "#f59e0b", "#eab308", "#84cc16", "#22c55e", "#10b981", "#14b8a6",
        "#06b6d4", "#0ea5e9", "#3b82f6", "#6366f1", "#8b5cf6", "#a855f7", "#d946ef", "#ec4899",
        "#f43f5e", "#a1a1aa", "#737373", "#525252", "#334155", "#888888",
    )

    val mainLabels = listOf(
        Label("Sleep", "#888888"),
        Label("Phone", "#f87171"),
        Label("Study", "#3b82f6"),
        Label("Meals", "#facc15"),
        Label("Exercise", "#22c55e"),
        Label("Rest", "#a78bfa"),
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
        Label("Walk", "#c4b5fd", "Rest"),
    )

    /**
     * Independent label set for the Week calendar. The category (main label)
     * only sets the colour; the event's own name is what gets shown.
     */
    val weekMainLabels = listOf(
        Label("考试", "#ef4444"),
        Label("竞赛", "#f97316"),
        Label("课程", "#3b82f6"),
        Label("实验", "#22c55e"),
    )

    /**
     * Independent label set for Habits. Kept separate from Time labels on
     * purpose: a habit's "Study" does not create a Time record label, and
     * editing Time labels never changes how habits are grouped.
     */
    val habitLabels = listOf(
        Label("Study", "#3b82f6"),
        Label("Exercise", "#22c55e"),
        Label("Phone", "#ef4444"),
        Label("Reading", "#8b5cf6"),
        Label("Health", "#f59e0b"),
    )
}
