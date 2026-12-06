package com.example.idem.data.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.idem.IdemApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Runs the once-a-day usage snapshot away from the main thread. [goAsync] keeps
 * the broadcast alive while the system query and the local write finish.
 */
class UsageCollectReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != UsageCollectScheduler.ACTION) return
        val app = context.applicationContext as? IdemApplication ?: return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val days = runCatching { app.container.usageCollector.collectRecent(3) }
                    .getOrDefault(emptyList())
                if (days.isNotEmpty()) app.container.usage.upsertAll(days)
            } finally {
                pending.finish()
            }
        }
    }
}
