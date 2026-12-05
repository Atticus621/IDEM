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
import com.example.idem.data.local.KeyValueStore

/**
 * Optional ongoing notification that opens the lock-screen quick-add window.
 * The notification is public so its action can be used while the device is
 * locked; the activity draws over the keyguard via showWhenLocked.
 */
class QuickAddNotifier(
    private val context: Context,
    private val store: KeyValueStore,
) {

    fun isEnabled(): Boolean = store.getInt(KEY_ENABLED, 0) == 1

    fun setEnabled(enabled: Boolean) {
        store.putInt(KEY_ENABLED, if (enabled) 1 else 0)
        if (enabled) show() else cancel()
    }

    /** Re-posts after app start / reboot when the user enabled it. */
    fun showIfEnabled() {
        if (isEnabled()) show()
    }

    // The "Open IDEM" action intentionally launches MainActivity (which needs
    // an unlock); the "Add record" action itself is a broadcast.
    @SuppressLint("LaunchActivityFromNotification")
    fun show() {
        if (!canPostNotifications()) return
        createChannel()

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
            .setContentTitle("Quick add time record")
            .setContentText("Tap to record what you're doing now")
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
        } catch (e: SecurityException) {
            // POST_NOTIFICATIONS revoked after the permission check.
        }
    }

    fun cancel() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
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
