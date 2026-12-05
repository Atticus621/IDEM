package com.example.idem.ui.settings

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.idem.core.Clock
import com.example.idem.data.model.AppInfo
import com.example.idem.data.platform.QuickAddNotifier
import com.example.idem.data.repository.OpResult
import com.example.idem.data.service.BackupManager
import com.example.idem.data.service.ScheduleService
import com.example.idem.domain.AppVersion
import com.example.idem.ui.components.FeedbackState
import com.example.idem.util.Schedule
import com.example.idem.util.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** State + actions for Settings: updates, backups and schedule import/export. */
class SettingsViewModel(
    application: Application,
    private val clock: Clock,
    private val backups: BackupManager,
    private val scheduleService: ScheduleService,
    private val quickAddNotifier: QuickAddNotifier,
    private val feedback: FeedbackState,
) : AndroidViewModel(application) {

    private val context: Context
        get() = getApplication()

    var busy by mutableStateOf<String?>(null)
        private set

    var quickAddEnabled by mutableStateOf(quickAddNotifier.isEnabled())
        private set

    fun updateQuickAddEnabled(enabled: Boolean) {
        if (enabled && !Settings.canDrawOverlays(context)) {
            feedback.notify(
                "Enable “Display over other apps” for IDEM so the quick-add card can open over the lock screen.",
            )
            return
        }
        quickAddNotifier.setEnabled(enabled)
        quickAddEnabled = quickAddNotifier.isEnabled()
        feedback.notify(
            if (enabled) {
                "Quick-add notification enabled. Tap “Add record” on the lock screen."
            } else {
                "Quick-add notification disabled."
            },
        )
    }

    // ---------- self-update ----------

    fun checkForUpdates() {
        if (busy != null) return
        viewModelScope.launch {
            busy = "Checking…"
            val release = withContext(Dispatchers.IO) { Updater.latestRelease() }
            busy = null
            when {
                release == null ->
                    feedback.notify("Could not reach the update server. Check your connection.")
                release.apkUrl == null ->
                    feedback.notify("Latest version ${release.version} has no APK to download yet.")
                !AppVersion.isNewer(release.version, AppInfo.VERSION) ->
                    feedback.notify("You're up to date (v${AppInfo.VERSION}).")
                else -> feedback.askConfirm(
                    "New version ${release.version} is available (current ${AppInfo.VERSION}). Download and install?",
                ) {
                    downloadAndInstall(release.apkUrl)
                }
            }
        }
    }

    private fun downloadAndInstall(apkUrl: String) {
        viewModelScope.launch {
            val file = File(context.cacheDir, "update.apk")
            busy = "Downloading… 0%"
            val ok = withContext(Dispatchers.IO) {
                Updater.downloadApk(apkUrl, file) { pct -> busy = "Downloading… $pct%" }
            }
            busy = null
            if (ok) Updater.install(context, file) else feedback.notify("Download failed. Please try again.")
        }
    }

    // ---------- backup ----------

    fun exportBackup(): String = backups.export()

    fun importBackup(text: String) {
        when (val result = backups.import(text)) {
            OpResult.Success -> feedback.notify("Import complete.")
            is OpResult.Failure -> feedback.notify(result.message)
        }
    }

    /** Confirms destructive backup import, then closes the calling dialog. */
    fun confirmImportBackup(text: String, onImported: () -> Unit) {
        feedback.askConfirm("Importing will overwrite all current data. Continue?") {
            when (val result = backups.import(text)) {
                OpResult.Success -> {
                    feedback.notify("Import complete.")
                    onImported()
                }
                is OpResult.Failure -> feedback.notify(result.message)
            }
        }
    }

    fun notify(message: String) = feedback.notify(message)

    fun clearAllData() {
        feedback.askConfirm("Clear all data? Labels, records and habits will be deleted.") {
            backups.clearAll()
            feedback.notify("All local data cleared.")
        }
    }

    // ---------- schedule import / export ----------

    fun importScheduleText(text: String) {
        if (text.trimStart().startsWith("BEGIN:VCALENDAR", ignoreCase = true)) {
            notifyImported(scheduleService.importIcs(text))
        } else {
            val n = scheduleService.importJson(text)
            feedback.notify(
                when {
                    n < 0 -> "Import failed: not valid JSON."
                    n == 0 -> "No events found in the file."
                    else -> "Imported $n schedule events."
                },
            )
        }
    }

    fun importSystemCalendar() {
        viewModelScope.launch {
            val now = clock.now()
            val from = now - 30L * 24 * 60 * 60 * 1000L
            val to = now + 180L * 24 * 60 * 60 * 1000L
            val imported = withContext(Dispatchers.IO) { Schedule.readSystemCalendar(context, from, to) }
            notifyImported(scheduleService.importExternal(imported))
        }
    }

    fun exportScheduleIcs(): String = scheduleService.exportIcs()

    fun exportScheduleJson(): String = scheduleService.exportJson()

    fun clearSchedule() {
        feedback.askConfirm("Clear all schedule events?") {
            scheduleService.clear()
            feedback.notify("Schedule cleared.")
        }
    }

    private fun notifyImported(count: Int) {
        feedback.notify(
            if (count <= 0) "No calendar events found." else "Imported $count schedule events.",
        )
    }
}
