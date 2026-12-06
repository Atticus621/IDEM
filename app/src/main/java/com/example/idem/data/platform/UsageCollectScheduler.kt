package com.example.idem.data.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Daily background collection so screen-time history exists even on days the
 * user never opens IDEM. Inexact repeating alarms need no special permission
 * and survive normal Doze batching; the receiver collects the last few days to
 * cover any delay.
 */
object UsageCollectScheduler {
    const val ACTION = "com.example.idem.action.COLLECT_USAGE"
    private const val REQUEST_CODE = 2001

    fun schedule(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, UsageCollectReceiver::class.java).apply {
            action = ACTION
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val firstRun = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Fires roughly once a day. Exact alarms would need SCHEDULE_EXACT_ALARM
        // and are unnecessary for a history snapshot.
        am.setInexactRepeating(
            // No wake-up: the snapshot can run the next time the phone is
            // awake, and the receiver collects the last few days anyway.
            AlarmManager.RTC,
            firstRun,
            AlarmManager.INTERVAL_DAY,
            pi,
        )
    }
}
