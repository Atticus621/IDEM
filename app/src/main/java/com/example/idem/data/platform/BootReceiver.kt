package com.example.idem.data.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.idem.IdemApplication

/** Re-posts the optional quick-add notification after reboot or app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val app = context.applicationContext as? IdemApplication ?: return
        app.container.quickAddNotifier.showIfEnabled()
        UsageCollectScheduler.schedule(context)
    }
}
