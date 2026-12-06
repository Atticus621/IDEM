package com.example.idem.data.local

import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.AppInfo

/**
 * One place for persisted-data schema handling.
 *
 * Rules for changing the data shape:
 *  1. bump [AppInfo.SCHEMA_VERSION];
 *  2. add an explicit branch below that rewrites old on-disk data;
 *  3. keep every parser tolerant of missing fields;
 *  4. add a test in `JsonCodecTest` / `BackupManagerTest`.
 */
object StoreSchema {
    fun ensure(store: KeyValueStore, clock: Clock) {
        val stored = store.getInt(StoreKeys.SCHEMA_VERSION, 0)
        if (stored == AppInfo.SCHEMA_VERSION) return

        // v1 -> v5 were reader-side only (tolerant parsers + defaults).
        // Schema 6 adds DailyTask.createdDate; give existing tasks a start
        // date so today's additions stop showing up on earlier days. The
        // earliest completion is the best available evidence of when a task
        // began; a never-completed task is anchored to today.
        if (stored < 6) backfillDailyCreatedDates(store, Dates.dateStr(clock.now()))

        // Schema 7 adds UsageRepository's `usageDays` key. Absence simply
        // means no screen-time history yet, so no rewrite is needed.

        // Schema 8 adds habit counts/targets/limits and the isolated
        // `habitLabels` set. Every parser defaults missing fields to 1 (or 0
        // for counts) and no label, so older data loads without a rewrite;
        // LabelRepository persists the default habit labels on first read.

        store.putInt(StoreKeys.SCHEMA_VERSION, AppInfo.SCHEMA_VERSION)
    }

    private fun backfillDailyCreatedDates(store: KeyValueStore, today: String) {
        val raw = store.getString(StoreKeys.DAILY_TASKS) ?: return
        val tasks = HabitCodec.parseDaily(raw) ?: return
        val migrated = tasks.map { task ->
            if (task.createdDate.isNotEmpty()) {
                task
            } else {
                task.copy(createdDate = task.completedDates.minOrNull() ?: today)
            }
        }
        if (migrated != tasks) {
            store.putString(StoreKeys.DAILY_TASKS, HabitCodec.encodeDaily(migrated, today))
        }
    }
}
