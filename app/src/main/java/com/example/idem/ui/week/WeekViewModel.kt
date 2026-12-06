package com.example.idem.ui.week

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.model.Label
import com.example.idem.data.model.LabelKind
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.OpResult
import com.example.idem.data.repository.ScheduleRepository
import com.example.idem.domain.EventTimeInput
import com.example.idem.domain.EventTimeResult
import com.example.idem.ui.components.FeedbackState
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

sealed interface EventDialogState {
    data class Add(val startMillis: Long) : EventDialogState
    data class Edit(val eventId: String) : EventDialogState
}

enum class CalendarViewMode { Week, Month }

/** State + actions for the Week calendar. */
class WeekViewModel(
    private val schedule: ScheduleRepository,
    private val labels: LabelRepository,
    private val clock: Clock,
    private val feedback: FeedbackState,
) : ViewModel() {

    val allEvents: StateFlow<List<CalendarEvent>> = schedule.events
    val weekCategories: StateFlow<List<Label>> = labels.weekLabels

    var weekStartMillis by mutableLongStateOf(Dates.startOfWeek(clock.now()))
        private set
    var monthMillis by mutableLongStateOf(Dates.startOfMonth(clock.now()))
        private set
    var viewMode by mutableStateOf(CalendarViewMode.Week)
        private set
    var dialog by mutableStateOf<EventDialogState?>(null)
        private set
    var selectedCategory by mutableStateOf<Label?>(null)
        private set
    var pickerEvents by mutableStateOf<List<CalendarEvent>?>(null)
        private set
    var showCategoryManager by mutableStateOf(false)
        private set

    // ---------- navigation ----------

    fun changeWeek(offset: Int) {
        weekStartMillis = Dates.addDays(weekStartMillis, offset * 7)
    }

    fun changeMonth(offset: Int) {
        monthMillis = Dates.addMonths(monthMillis, offset)
    }

    /** Prev/next in whichever view is visible. */
    fun changePage(offset: Int) {
        if (viewMode == CalendarViewMode.Month) changeMonth(offset) else changeWeek(offset)
    }

    fun switchMode(mode: CalendarViewMode) {
        viewMode = mode
        if (mode == CalendarViewMode.Month) {
            // A Monday can fall in the previous month; use mid-week so the
            // month that owns most of the visible week is shown.
            monthMillis = Dates.startOfMonth(Dates.addDays(weekStartMillis, 3))
        }
    }

    /** Tapping a month cell jumps to that week. */
    fun openWeekForDay(dayMillis: Long) {
        weekStartMillis = Dates.startOfWeek(dayMillis)
        viewMode = CalendarViewMode.Week
    }

    fun goThisWeek() {
        val now = clock.now()
        weekStartMillis = Dates.startOfWeek(now)
        monthMillis = Dates.startOfMonth(now)
    }

    fun setWeekFromDate(year: Int, monthZeroBased: Int, day: Int) {
        val dayMillis = Dates.fromDate(year, monthZeroBased, day)
        weekStartMillis = Dates.startOfWeek(dayMillis)
        monthMillis = Dates.startOfMonth(dayMillis)
    }

    // ---------- event dialog ----------

    fun openAddEvent(startMillis: Long) {
        selectedCategory = weekCategories.value.firstOrNull()
        dialog = EventDialogState.Add(startMillis)
    }

    fun openEditEvent(id: String) {
        val event = allEvents.value.firstOrNull { it.id == id } ?: return
        selectedCategory = weekCategories.value.firstOrNull { it.name == event.categoryName }
            ?: Label(event.categoryName, event.categoryColor)
        dialog = EventDialogState.Edit(id)
    }

    fun closeEventDialog() {
        dialog = null
        selectedCategory = null
    }

    fun editingEvent(): CalendarEvent? {
        val id = (dialog as? EventDialogState.Edit)?.eventId ?: return null
        return allEvents.value.firstOrNull { it.id == id }
    }

    /** The day the event being edited/created belongs to. */
    fun dialogDayMillis(): Long = when (val state = dialog) {
        is EventDialogState.Add -> Dates.startOfDay(state.startMillis)
        is EventDialogState.Edit -> editingEvent()?.let { Dates.startOfDay(it.start) }
            ?: Dates.startOfDay(clock.now())
        null -> Dates.startOfDay(clock.now())
    }

    fun dialogInitialStartMillis(): Long = when (val state = dialog) {
        is EventDialogState.Add -> state.startMillis
        is EventDialogState.Edit -> editingEvent()?.start ?: clock.now()
        null -> clock.now()
    }

    fun dialogInitialEndMillis(): Long {
        val start = dialogInitialStartMillis()
        return editingEvent()?.end ?: (start + 60 * 60 * 1000L)
    }

    fun selectCategory(label: Label) {
        selectedCategory = label
    }

    fun saveEvent(
        name: String,
        startHourText: String,
        startMinuteText: String,
        endHourText: String,
        endMinuteText: String,
        location: String,
        remind: Boolean,
    ) {
        val category = selectedCategory
        if (category == null) {
            feedback.notify("Please choose a category first.")
            return
        }
        val title = name.trim()
        if (title.isEmpty()) {
            feedback.notify("Please enter a name.")
            return
        }
        when (val result = EventTimeInput.resolve(
            dayMillis = dialogDayMillis(),
            startHourText = startHourText,
            startMinuteText = startMinuteText,
            endHourText = endHourText,
            endMinuteText = endMinuteText,
        )) {
            is EventTimeResult.Invalid -> feedback.notify(result.message)
            is EventTimeResult.Ok -> {
                val existing = editingEvent()
                schedule.upsert(
                    CalendarEvent(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        categoryName = category.name,
                        categoryColor = category.color,
                        title = title,
                        start = result.span.start,
                        end = result.span.end,
                        location = location.trim(),
                        remind = remind,
                    ),
                )
                closeEventDialog()
            }
        }
    }

    fun deleteEditingEvent() {
        val event = editingEvent() ?: return
        feedback.askConfirm("Delete this event?") {
            schedule.delete(event.id)
            closeEventDialog()
        }
    }

    // ---------- overlapping-event picker ----------

    fun openEventPicker(events: List<CalendarEvent>) {
        pickerEvents = events
    }

    fun closeEventPicker() {
        pickerEvents = null
    }

    fun selectPickedEvent(id: String) {
        closeEventPicker()
        openEditEvent(id)
    }

    // ---------- week category management ----------

    fun openCategoryManager() {
        showCategoryManager = true
    }

    fun closeCategoryManager() {
        showCategoryManager = false
    }

    fun addCategory(name: String, color: String): OpResult =
        labels.add(LabelKind.WeekCategory, name, color)

    fun renameCategory(index: Int, newName: String): OpResult {
        val old = labels.weekLabels.value.getOrNull(index) ?: return OpResult.Failure("That category no longer exists.")
        val result = labels.rename(LabelKind.WeekCategory, index, newName)
        if (result is OpResult.Success && selectedCategory?.name == old.name) {
            selectedCategory = selectedCategory?.copy(name = newName.trim())
        }
        return result
    }

    fun setCategoryColor(index: Int, color: String): OpResult {
        val old = labels.weekLabels.value.getOrNull(index) ?: return OpResult.Failure("That category no longer exists.")
        val result = labels.setColor(LabelKind.WeekCategory, index, color)
        if (result is OpResult.Success && selectedCategory?.name == old.name) {
            selectedCategory = selectedCategory?.copy(color = color)
        }
        return result
    }

    fun deleteCategory(index: Int) {
        val removed = labels.weekLabels.value.getOrNull(index) ?: return
        feedback.askConfirm("Delete the category \"${removed.name}\"?") {
            when (val result = labels.delete(LabelKind.WeekCategory, index)) {
                is OpResult.Failure -> feedback.notify(result.message)
                OpResult.Success -> if (selectedCategory?.name == removed.name) selectedCategory = null
            }
        }
    }
}
