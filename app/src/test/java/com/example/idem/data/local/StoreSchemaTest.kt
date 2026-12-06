package com.example.idem.data.local

import com.example.idem.FakeClock
import com.example.idem.InMemoryKeyValueStore
import com.example.idem.core.Dates
import com.example.idem.data.model.AppInfo
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class StoreSchemaTest {

    private val today = Dates.fromDate(2026, 11, 6)

    private fun legacyDaily(tasks: JSONArray): String =
        JSONObject().put("lastReset", "2026-12-06").put("tasks", tasks).toString()

    @Test
    fun schema6_backfillsCreatedDateFromEarliestCompletion() {
        val store = InMemoryKeyValueStore(
            mapOf(
                StoreKeys.DAILY_TASKS to legacyDaily(
                    JSONArray().put(
                        JSONObject()
                            .put("id", "1")
                            .put("name", "Read")
                            .put("completedDates", JSONArray().put("2026-12-05").put("2026-12-03")),
                    ),
                ),
            ),
        )
        store.putInt(StoreKeys.SCHEMA_VERSION, 5)

        StoreSchema.ensure(store, FakeClock(today))

        assertEquals(AppInfo.SCHEMA_VERSION, store.getInt(StoreKeys.SCHEMA_VERSION, 0))
        val task = HabitCodec.parseDaily(store.getString(StoreKeys.DAILY_TASKS))!!.single()
        assertEquals("2026-12-03", task.createdDate)
    }

    @Test
    fun schema6_anchorsNeverCompletedTaskToToday() {
        val store = InMemoryKeyValueStore(
            mapOf(
                StoreKeys.DAILY_TASKS to legacyDaily(
                    JSONArray().put(JSONObject().put("id", "1").put("name", "Meditate")),
                ),
            ),
        )
        store.putInt(StoreKeys.SCHEMA_VERSION, 5)

        StoreSchema.ensure(store, FakeClock(today))

        val task = HabitCodec.parseDaily(store.getString(StoreKeys.DAILY_TASKS))!!.single()
        assertEquals("2026-12-06", task.createdDate)
    }

    @Test
    fun schema6_keepsAnExistingCreatedDate() {
        val store = InMemoryKeyValueStore(
            mapOf(
                StoreKeys.DAILY_TASKS to legacyDaily(
                    JSONArray().put(
                        JSONObject()
                            .put("id", "1")
                            .put("name", "Read")
                            .put("createdDate", "2026-12-01"),
                    ),
                ),
            ),
        )
        store.putInt(StoreKeys.SCHEMA_VERSION, 5)

        StoreSchema.ensure(store, FakeClock(today))

        val task = HabitCodec.parseDaily(store.getString(StoreKeys.DAILY_TASKS))!!.single()
        assertEquals("2026-12-01", task.createdDate)
    }
}
