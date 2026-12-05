package com.example.idem.data.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.idem.ui.quickadd.QuickAddActivity

/**
 * Notification actions use a broadcast instead of an activity PendingIntent.
 * On a secure lock screen, an activity PendingIntent makes SystemUI show the
 * PIN/pattern bouncer first; a broadcast can start the showWhenLocked window
 * directly.
 */
class QuickAddLaunchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_QUICK_ADD) return
        val activity = Intent(context, QuickAddActivity::class.java).apply {
            action = ACTION_QUICK_ADD
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(activity)
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.example.idem.action.QUICK_ADD"
    }
}
