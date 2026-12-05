package com.example.idem

import com.example.idem.core.Clock
import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.repository.ReminderGateway

class InMemoryKeyValueStore(initialStrings: Map<String, String> = emptyMap()) : KeyValueStore {
    private val strings = initialStrings.toMutableMap()
    private val ints = mutableMapOf<String, Int>()

    override fun getString(key: String): String? = strings[key]

    override fun putString(key: String, value: String) {
        strings[key] = value
    }

    override fun getInt(key: String, defaultValue: Int): Int = ints[key] ?: defaultValue

    override fun putInt(key: String, value: Int) {
        ints[key] = value
    }

    override fun contains(key: String): Boolean = strings.containsKey(key) || ints.containsKey(key)

    override fun remove(key: String) {
        strings.remove(key)
        ints.remove(key)
    }

    override fun clear() {
        strings.clear()
        ints.clear()
    }
}

class FakeClock(var current: Long) : Clock {
    override fun now(): Long = current
}

class FakeReminderGateway : ReminderGateway {
    val scheduled = mutableListOf<CalendarEvent>()
    val cancelled = mutableListOf<String>()

    override fun schedule(event: CalendarEvent) {
        scheduled += event
    }

    override fun cancel(eventId: String) {
        cancelled += eventId
    }
}
