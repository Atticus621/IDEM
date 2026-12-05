package com.example.idem.data.local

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
    fun ensure(store: KeyValueStore) {
        val stored = store.getInt(StoreKeys.SCHEMA_VERSION, 0)
        if (stored == AppInfo.SCHEMA_VERSION) return

        // v1 -> v2..v4: all migrations so far are reader-side (tolerant
        // parsers + default values); no destructive rewrite is needed.
        // Future migrations should read/rewrite keys here before bumping.
        store.putInt(StoreKeys.SCHEMA_VERSION, AppInfo.SCHEMA_VERSION)
    }
}
