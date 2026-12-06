package com.example.idem.data.local

/** Storage keys. Changing a key requires a migration in [StoreSchema]. */
object StoreKeys {
    const val SCHEMA_VERSION = "schemaVersion"
    const val MAIN_LABELS = "mainLabelList"
    const val SUB_LABELS = "subLabelList"
    const val WEEK_LABELS = "weekMainLabelList"
    /** Habits' own label set, independent from Time's main/sub labels. */
    const val HABIT_LABELS = "habitLabelList"
    const val RECORDS = "timeRecords"
    const val EVENTS = "calendarEvents"
    const val DAILY_TASKS = "dailyTasks"
    const val POSITIVE_TASKS = "positiveTasks"
    const val NEGATIVE_BEHAVIORS = "negativeBehaviors"
    const val USAGE_DAYS = "usageDays"
}
