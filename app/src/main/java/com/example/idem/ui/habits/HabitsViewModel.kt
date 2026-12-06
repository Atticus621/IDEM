package com.example.idem.ui.habits

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import com.example.idem.data.repository.HabitRepository
import com.example.idem.ui.components.FeedbackState
import kotlinx.coroutines.flow.StateFlow

/** State + actions for the Habits tab. */
class HabitsViewModel(
    private val habits: HabitRepository,
    private val clock: Clock,
    private val feedback: FeedbackState,
) : ViewModel() {

    val dailyTasks: StateFlow<List<DailyTask>> = habits.dailyTasks
    val positiveTasks: StateFlow<List<PositiveTask>> = habits.positiveTasks
    val negativeBehaviors: StateFlow<List<NegativeBehavior>> = habits.negativeBehaviors

    /** The day shown in the Daily sub-tab; history is read-only. */
    var viewDayMillis by mutableLongStateOf(Dates.startOfDay(clock.now()))
        private set

    fun prevDay() {
        viewDayMillis = Dates.addDays(viewDayMillis, -1)
    }

    fun nextDay() {
        viewDayMillis = Dates.addDays(viewDayMillis, 1)
    }

    fun setViewDay(year: Int, monthZeroBased: Int, day: Int) {
        viewDayMillis = Dates.fromDate(year, monthZeroBased, day)
    }

    /** Jump back to the real today, like the Week tab's Today button. */
    fun goToday() {
        viewDayMillis = Dates.startOfDay(clock.now())
    }

    // ---------- daily ----------

    fun addDaily(name: String) = habits.addDaily(name)

    fun toggleDaily(id: String) = habits.toggleDaily(id)

    fun deleteDaily(id: String) {
        feedback.askConfirm("Delete this daily task?") { habits.deleteDaily(id) }
    }

    // ---------- positive ----------

    fun addPositive(name: String) = habits.addPositive(name)

    fun togglePositive(id: String) = habits.togglePositive(id)

    fun deletePositive(id: String) {
        feedback.askConfirm("Delete this goal?") { habits.deletePositive(id) }
    }

    // ---------- negative ----------

    fun addNegative(name: String) = habits.addNegative(name)

    fun addNegativeRecord(id: String) = habits.addNegativeRecord(id)

    fun undoNegativeRecord(id: String) {
        feedback.askConfirm("Undo the most recent record?") { habits.undoNegativeRecord(id) }
    }

    fun deleteNegative(id: String) {
        feedback.askConfirm("Delete this habit and all of its records?") { habits.deleteNegative(id) }
    }
}
