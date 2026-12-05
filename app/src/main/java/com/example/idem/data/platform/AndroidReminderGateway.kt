package com.example.idem.data.platform

import android.content.Context
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.repository.ReminderGateway
import com.example.idem.util.ReminderScheduler

/** Bridges the pure repository layer to Android alarms. */
class AndroidReminderGateway(private val context: Context) : ReminderGateway {
    override fun schedule(event: CalendarEvent) = ReminderScheduler.schedule(context, event)
    override fun cancel(eventId: String) = ReminderScheduler.cancel(context, eventId)
}
