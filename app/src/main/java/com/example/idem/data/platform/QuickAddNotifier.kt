package com.example.idem.data.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.idem.MainActivity
import com.example.idem.R
import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.repository.RecordRepository
import com.example.idem.domain.RecordQueries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Optional ongoing notification that opens the lock-screen quick-add window.
 * Its text shows the activity currently in progress and how long it has run,
 * refreshing periodically while the process is alive.
 * The notification is public so its action can be used while the device is
 * locked; the activity draws over the keyguard via showWhenLocked.
 */
class QuickAddNotifier(
    private val context: Context,
    private val store: KeyValueStore,
    private val records: RecordRepository,
    private val clock: Clock,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var updateJob: Job? = null
    private var recordsJob: Job? = null

    fun isEnabled(): Boolean = store.getInt(KEY_ENABLED, 0) == 1

    fun setEnabled(enabled: Boolean) {
        store.putInt(KEY_ENABLED, if (enabled) 1 else 0)
        if (enabled) {
            show()
            startUpdates()
        } else {
            cancel()
        }
    }

    /** Re-posts after app start / reboot when the user enabled it. */
    fun showIfEnabled() {
        if (isEnabled()) {
            show()
            startUpdates()
        }
    }

    /** Keeps the duration in the notification fresh while the app process lives. */
    private fun startUpdates() {
        if (updateJob?.isActive == true) return
        // A record change switches the activity immediately; the ticker keeps
        // the elapsed time moving while nothing changes.
        recordsJob = scope.launch {
            records.records.collect { if (isEnabled()) show() }
        }
        updateJob = scope.launch {
            while (isActive) {
                delay(30_000)
                if (isEnabled()) show()
            }
        }
    }

    private fun stopUpdates() {
        updateJob?.cancel()
        recordsJob?.cancel()
        updateJob = null
        recordsJob = null
    }

    // The "Open IDEM" action intentionally launches MainActivity (which needs
    // an unlock); the "Add record" action itself is a broadcast.
    @SuppressLint("LaunchActivityFromNotification")
    fun show() {
        if (!isEnabled() || !canPostNotifications()) return
        createChannel()

        val now = clock.now()
        val current = RecordQueries.currentActivity(records.records.value, now)
        val title = current?.let { RecordQueries.label(it.record) } ?: "Quick add time record"
        val text = current?.let {
            "${Dates.durationText(it.elapsedMillis)} · since ${sinceText(it.record.timestamp, now)} · tap to switch"
        } ?: "Tap to record what you're doing now"

        val quickIntent = Intent(context, QuickAddLaunchReceiver::class.java).apply {
            action = QuickAddLaunchReceiver.ACTION_QUICK_ADD
        }
        val quickPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_QUICK_ADD,
            quickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(quickPendingIntent)
            .addAction(android.R.drawable.ic_input_add, "Add record", quickPendingIntent)
            .addAction(android.R.drawable.ic_menu_view, "Open IDEM", openPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS revoked after the permission check.
        }
    }

    fun cancel() {
        stopUpdates()
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    /** Shows the time only for today; older activities keep their full date. */
    private fun sinceText(timestamp: Long, now: Long): String =
        if (Dates.isSameDay(timestamp, now)) {
            Dates.hhmm(timestamp)
        } else {
            Dates.dateTimeMinute(timestamp)
        }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Remove the original low-importance channel if upgrading in place.
        nm.deleteNotificationChannel("quick_add")
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Quick add",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Lock-screen shortcut to add a time record"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            },
        )
    }

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val KEY_ENABLED = "quickAddNotificationEnabled"
        const val CHANNEL_ID = "quick_add_v2"
        const val NOTIFICATION_ID = 1001
        const val REQUEST_QUICK_ADD = 1001
        const val REQUEST_OPEN_APP = 1002
    }
}
