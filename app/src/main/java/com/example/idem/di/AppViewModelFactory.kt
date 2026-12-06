package com.example.idem.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.idem.ui.habits.HabitsViewModel
import com.example.idem.ui.quickadd.QuickAddViewModel
import com.example.idem.ui.settings.SettingsViewModel
import com.example.idem.ui.time.TimeViewModel
import com.example.idem.ui.usage.UsageViewModel
import com.example.idem.ui.week.WeekViewModel

/** Creates each screen ViewModel with exactly its own dependencies. */
class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(TimeViewModel::class.java) -> TimeViewModel(
                container.records,
                container.labels,
                container.clock,
                container.feedback,
            )
            modelClass.isAssignableFrom(WeekViewModel::class.java) -> WeekViewModel(
                container.schedule,
                container.labels,
                container.clock,
                container.feedback,
            )
            modelClass.isAssignableFrom(HabitsViewModel::class.java) -> HabitsViewModel(
                container.habits,
                container.labels,
                container.clock,
                container.feedback,
            )
            modelClass.isAssignableFrom(UsageViewModel::class.java) -> UsageViewModel(
                container.usage,
                container.usageCollector,
                container.clock,
                container.feedback,
            )
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
                container.application,
                container.clock,
                container.backups,
                container.scheduleService,
                container.quickAddNotifier,
                container.feedback,
            )
            modelClass.isAssignableFrom(QuickAddViewModel::class.java) -> QuickAddViewModel(
                container.records,
                container.labels,
                container.clock,
            )
            else -> error("Unknown ViewModel: ${modelClass.name}")
        }
        return viewModel as T
    }
}
