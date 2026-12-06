package com.example.idem.ui.habits

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.Label
import com.example.idem.data.model.LabelKind
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import com.example.idem.data.repository.HabitRepository
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.OpResult
import com.example.idem.ui.components.FeedbackState
import kotlinx.coroutines.flow.StateFlow

/** Which habit the edit dialog is changing. */
sealed interface HabitEditTarget {
    data class Daily(val id: String) : HabitEditTarget
    data class Positive(val id: String) : HabitEditTarget
    data class Negative(val id: String) : HabitEditTarget
}

/** State + actions for the Habits tab. */
class HabitsViewModel(
    private val habits: HabitRepository,
    private val labels: LabelRepository,
    private val clock: Clock,
    private val feedback: FeedbackState,
) : ViewModel() {

    val dailyTasks: StateFlow<List<DailyTask>> = habits.dailyTasks
    val positiveTasks: StateFlow<List<PositiveTask>> = habits.positiveTasks
    val negativeBehaviors: StateFlow<List<NegativeBehavior>> = habits.negativeBehaviors

    /** Habits use their own label set; Time labels are never touched. */
    val habitLabels: StateFlow<List<Label>> = labels.habitLabels

    /** The day shown in the Daily sub-tab; history is read-only. */
    var viewDayMillis by mutableLongStateOf(Dates.startOfDay(clock.now()))
        private set

    var editTarget by mutableStateOf<HabitEditTarget?>(null)
        private set
    var showLabelManager by mutableStateOf(false)
        private set

    val todayMillis: Long
        get() = Dates.startOfDay(clock.now())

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

    fun addDaily(name: String) = habits.addDaily(name, labelName = defaultLabelName())

    fun incrementDaily(id: String) = habits.incrementDaily(id)

    fun decrementDaily(id: String) = habits.decrementDaily(id)

    fun deleteDaily(id: String) {
        feedback.askConfirm("Delete this daily task?") { habits.deleteDaily(id) }
    }

    // ---------- positive ----------

    fun addPositive(name: String) = habits.addPositive(name, labelName = defaultLabelName())

    fun incrementPositive(id: String) = habits.incrementPositive(id)

    fun decrementPositive(id: String) = habits.decrementPositive(id)

    fun deletePositive(id: String) {
        feedback.askConfirm("Delete this goal?") { habits.deletePositive(id) }
    }

    // ---------- negative ----------

    fun addNegative(name: String) = habits.addNegative(name, labelName = negativeDefaultLabelName())

    fun addNegativeRecord(id: String) = habits.addNegativeRecord(id)

    fun undoNegativeRecord(id: String) {
        feedback.askConfirm("Undo the most recent record?") { habits.undoNegativeRecord(id) }
    }

    fun deleteNegative(id: String) {
        feedback.askConfirm("Delete this habit and all of its records?") { habits.deleteNegative(id) }
    }

    // ---------- editing name / count / label ----------

    fun openEditDaily(id: String) {
        editTarget = HabitEditTarget.Daily(id)
    }

    fun openEditPositive(id: String) {
        editTarget = HabitEditTarget.Positive(id)
    }

    fun openEditNegative(id: String) {
        editTarget = HabitEditTarget.Negative(id)
    }

    fun closeEdit() {
        editTarget = null
    }

    fun editingDaily(): DailyTask? =
        (editTarget as? HabitEditTarget.Daily)?.let { target ->
            dailyTasks.value.firstOrNull { it.id == target.id }
        }

    fun editingPositive(): PositiveTask? =
        (editTarget as? HabitEditTarget.Positive)?.let { target ->
            positiveTasks.value.firstOrNull { it.id == target.id }
        }

    fun editingNegative(): NegativeBehavior? =
        (editTarget as? HabitEditTarget.Negative)?.let { target ->
            negativeBehaviors.value.firstOrNull { it.id == target.id }
        }

    /**
     * Saves the edit dialog. [count] is the daily target for daily/positive
     * habits and the per-day limit for negative ones.
     */
    fun saveEdit(name: String, count: Int, labelName: String) {
        when (val target = editTarget) {
            is HabitEditTarget.Daily -> habits.updateDaily(target.id, name, count, labelName)
            is HabitEditTarget.Positive -> habits.updatePositive(target.id, name, count, labelName)
            is HabitEditTarget.Negative -> habits.updateNegative(target.id, name, count, labelName)
            null -> Unit
        }
        editTarget = null
    }

    // ---------- habit label management ----------

    fun openLabelManager() {
        showLabelManager = true
    }

    fun closeLabelManager() {
        showLabelManager = false
    }

    fun addHabitLabel(name: String, color: String): OpResult =
        labels.add(LabelKind.Habit, name, color)

    fun renameHabitLabel(index: Int, newName: String): OpResult {
        val old = habitLabels.value.getOrNull(index) ?: return OpResult.Failure("That label no longer exists.")
        val result = labels.rename(LabelKind.Habit, index, newName)
        if (result is OpResult.Success) habits.renameLabel(old.name, newName.trim())
        return result
    }

    fun setHabitLabelColor(index: Int, color: String): OpResult =
        labels.setColor(LabelKind.Habit, index, color)

    fun deleteHabitLabel(index: Int) {
        val removed = habitLabels.value.getOrNull(index) ?: return
        feedback.askConfirm("Delete the habit label \"${removed.name}\"?") {
            when (val result = labels.delete(LabelKind.Habit, index)) {
                is OpResult.Failure -> feedback.notify(result.message)
                OpResult.Success -> habits.clearLabel(removed.name)
            }
        }
    }

    private fun defaultLabelName(): String = habitLabels.value.firstOrNull()?.name ?: ""

    /** Negative habits default to the "Phone" label when it exists. */
    private fun negativeDefaultLabelName(): String =
        habitLabels.value.firstOrNull { it.name.equals("Phone", ignoreCase = true) }?.name
            ?: defaultLabelName()
}
