package com.example.idem.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.idem.R
import com.example.idem.data.model.CalendarEvent

/** Posts the "event starting soon" notification when an alarm fires. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: "Event"
        val location = intent.getStringExtra("location") ?: ""
        val text = if (location.isNotEmpty()) "$name @ $location" else name

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "event_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Event reminders", NotificationManager.IMPORTANCE_HIGH),
            )
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("即将开始")
            .setContentText("$text · 30 分钟后开始")
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(name.hashCode(), notification)
        } catch (e: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }
}

/** Schedules/cancels a 30-minutes-before alarm for a calendar event. */
object ReminderScheduler {
    private const val LEAD_MS = 30 * 60 * 1000L

    fun schedule(context: Context, event: CalendarEvent) {
        cancel(context, event.id)
        if (!event.remind) return
        val triggerAt = event.start - LEAD_MS
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("name", event.title.ifEmpty { event.categoryName })
            putExtra("location", event.location)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            event.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    fun cancel(context: Context, eventId: String) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            eventId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pi)
        pi.cancel()
    }
}
