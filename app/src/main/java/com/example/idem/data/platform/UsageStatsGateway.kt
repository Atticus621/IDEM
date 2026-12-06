package com.example.idem.data.platform

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import com.example.idem.domain.UsageEvent
import com.example.idem.domain.UsageEventType
import com.example.idem.domain.UsageSession
import com.example.idem.domain.UsageSessions

/**
 * Thin Android boundary around [UsageStatsManager]. All policy lives in
 * `domain/Usage.kt`; this class only checks the special permission, reads raw
 * events and resolves app names.
 */
class UsageStatsGateway(private val context: Context) {

    /** True when the user granted "Usage access" to IDEM. */
    @Suppress("DEPRECATION")
    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * Reads foreground sessions between [beginMillis] and [endMillis].
     * Callers should pass a look-back before the first day so an activity that
     * started before midnight is still attributed correctly.
     */
    @Suppress("DEPRECATION")
    fun readSessions(beginMillis: Long, endMillis: Long): List<UsageSession> {
        if (!hasAccess()) return emptyList()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val raw = try {
            usm.queryEvents(beginMillis, endMillis)
        } catch (_: Exception) {
            return emptyList()
        } ?: return emptyList()

        val events = mutableListOf<UsageEvent>()
        val event = UsageEvents.Event()
        try {
            while (raw.hasNextEvent()) {
                raw.getNextEvent(event)
                val pkg = event.packageName ?: ""
                when (event.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND ->
                        if (pkg.isNotEmpty()) {
                            events += UsageEvent(event.timeStamp, pkg, UsageEventType.Foreground)
                        }

                    UsageEvents.Event.MOVE_TO_BACKGROUND ->
                        if (pkg.isNotEmpty()) {
                            events += UsageEvent(event.timeStamp, pkg, UsageEventType.Background)
                        }

                    UsageEvents.Event.SCREEN_NON_INTERACTIVE ->
                        events += UsageEvent(event.timeStamp, pkg, UsageEventType.ScreenOff)
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return UsageSessions.fromEvents(events, endMillis)
    }

    fun appLabel(packageName: String): String = try {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(info).toString()
    } catch (_: Exception) {
        // Uninstalled / hidden package: the raw package name is still useful.
        packageName
    }
}
