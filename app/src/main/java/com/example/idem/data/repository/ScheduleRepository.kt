package com.example.idem.data.repository

import com.example.idem.data.local.EventCodec
import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.model.CalendarEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Side effect boundary for "30 minutes before" alarms. */
interface ReminderGateway {
    fun schedule(event: CalendarEvent)
    fun cancel(eventId: String)
}

/** No-op implementation for tests and JVM-only environments. */
object NoopReminderGateway : ReminderGateway {
    override fun schedule(event: CalendarEvent) = Unit
    override fun cancel(eventId: String) = Unit
}

/**
 * Single owner of Week-calendar events. Reminder scheduling is part of every
 * write, so an edit/delete can never leave a stale alarm behind.
 */
class ScheduleRepository(
    private val store: KeyValueStore,
    private val reminders: ReminderGateway = NoopReminderGateway,
) {

    private val _events = MutableStateFlow(
        EventCodec.parse(store.getString(StoreKeys.EVENTS)) ?: emptyList(),
    )
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    fun upsert(event: CalendarEvent) {
        val exists = _events.value.any { it.id == event.id }
        val next = if (exists) {
            _events.value.map { if (it.id == event.id) event else it }
        } else {
            _events.value + event
        }
        commit(next)
        reminders.schedule(event)
    }

    /** Appends imported events. Callers are responsible for fresh ids. */
    fun addAll(imported: List<CalendarEvent>) {
        if (imported.isEmpty()) return
        commit(_events.value + imported)
        imported.forEach { reminders.schedule(it) }
    }

    fun delete(id: String) {
        commit(_events.value.filterNot { it.id == id })
        reminders.cancel(id)
    }

    fun clear() {
        val old = _events.value
        commit(emptyList())
        old.forEach { reminders.cancel(it.id) }
    }

    /** Replaces everything (backup import): cancel old alarms, schedule new. */
    fun replaceAll(list: List<CalendarEvent>) {
        val old = _events.value
        commit(list)
        old.forEach { reminders.cancel(it.id) }
        list.forEach { reminders.schedule(it) }
    }

    private fun commit(list: List<CalendarEvent>) {
        store.putString(StoreKeys.EVENTS, EventCodec.encode(list))
        _events.value = list
    }
}
