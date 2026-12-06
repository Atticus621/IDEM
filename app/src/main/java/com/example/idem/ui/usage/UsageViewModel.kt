package com.example.idem.ui.usage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.UsageDay
import com.example.idem.data.repository.UsageRepository
import com.example.idem.data.service.UsageCollector
import com.example.idem.ui.components.FeedbackState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** State + actions for the Apps (screen-time) tab. */
class UsageViewModel(
    private val usage: UsageRepository,
    private val collector: UsageCollector,
    private val clock: Clock,
    private val feedback: FeedbackState,
) : ViewModel() {

    val days: StateFlow<List<UsageDay>> = usage.days

    var viewDateMillis by mutableLongStateOf(Dates.startOfDay(clock.now()))
        private set

    var hasAccess by mutableStateOf(collector.hasAccess())
        private set

    var refreshing by mutableStateOf(false)
        private set

    init {
        refreshRecent()
    }

    // ---------- date navigation ----------

    fun prevDay() {
        viewDateMillis = Dates.addDays(viewDateMillis, -1)
    }

    fun nextDay() {
        viewDateMillis = Dates.addDays(viewDateMillis, 1)
    }

    fun setViewDate(year: Int, monthZeroBased: Int, day: Int) {
        viewDateMillis = Dates.fromDate(year, monthZeroBased, day)
    }

    fun goToday() {
        viewDateMillis = Dates.startOfDay(clock.now())
    }

    // ---------- collection ----------

    /** Called when the tab is opened and after returning from system settings. */
    fun refreshRecent() {
        if (refreshing) return
        if (!collector.hasAccess()) {
            hasAccess = false
            return
        }
        hasAccess = true
        refreshing = true
        viewModelScope.launch {
            try {
                val collected = withContext(Dispatchers.IO) {
                    runCatching { collector.collectRecent(7) }.getOrDefault(emptyList())
                }
                if (collected.isNotEmpty()) usage.upsertAll(collected)
            } finally {
                refreshing = false
            }
        }
    }

    /** On-demand refresh for the selected day (used by the date navigator). */
    fun ensureDayLoaded() {
        if (!collector.hasAccess()) {
            hasAccess = false
            return
        }
        hasAccess = true
        val dateStr = Dates.dateStr(viewDateMillis)
        if (usage.day(dateStr) != null) return
        val dayMillis = viewDateMillis
        viewModelScope.launch {
            val day = withContext(Dispatchers.IO) {
                runCatching { collector.collectDay(dayMillis) }.getOrNull()
            }
            if (day != null) usage.upsert(day)
        }
    }

    /** The user came back from the usage-access settings screen. */
    fun onAccessResult() {
        hasAccess = collector.hasAccess()
        if (hasAccess) refreshRecent()
    }

    fun notify(message: String) = feedback.notify(message)
}
