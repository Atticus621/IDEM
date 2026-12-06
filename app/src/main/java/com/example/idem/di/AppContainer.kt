package com.example.idem.di

import android.app.Application
import android.content.Context
import com.example.idem.core.Clock
import com.example.idem.core.SystemClock
import com.example.idem.data.local.SharedPreferencesStore
import com.example.idem.data.local.StoreSchema
import com.example.idem.data.platform.AndroidReminderGateway
import com.example.idem.data.platform.QuickAddNotifier
import com.example.idem.data.platform.UsageStatsGateway
import com.example.idem.data.repository.HabitRepository
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.RecordRepository
import com.example.idem.data.repository.ScheduleRepository
import com.example.idem.data.repository.UsageRepository
import com.example.idem.data.service.BackupManager
import com.example.idem.data.service.ScheduleService
import com.example.idem.data.service.UsageCollector
import com.example.idem.ui.components.FeedbackState

/**
 * Manual dependency graph — deliberately small.
 *
 * Repositories are process-wide singletons; ViewModels receive only the
 * dependencies they need. Swapping SharedPreferences for Room later means
 * changing [SharedPreferencesStore] here, not the UI.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val application: Application = appContext as Application
    val clock: Clock = SystemClock

    private val store = SharedPreferencesStore(appContext).also { StoreSchema.ensure(it, clock) }

    val labels = LabelRepository(store)
    val records = RecordRepository(store)
    val schedule = ScheduleRepository(store, AndroidReminderGateway(appContext))
    val habits = HabitRepository(store, clock)
    val usage = UsageRepository(store)
    val usageStats = UsageStatsGateway(appContext)
    val usageCollector = UsageCollector(usageStats, clock)

    val backups = BackupManager(labels, records, schedule, habits, usage)
    val scheduleService = ScheduleService(schedule, labels)
    val quickAddNotifier = QuickAddNotifier(appContext, store, records, clock)

    /** App-wide notice/confirm dialog state. */
    val feedback = FeedbackState()
}
