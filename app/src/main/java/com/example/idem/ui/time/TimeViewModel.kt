package com.example.idem.ui.time

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.Label
import com.example.idem.data.model.LabelKind
import com.example.idem.data.model.TimeRecord
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.OpResult
import com.example.idem.data.repository.RecordRepository
import com.example.idem.domain.RecordTimeInput
import com.example.idem.domain.RecordTimeResult
import com.example.idem.ui.components.FeedbackState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface RecordDialogState {
    data object Add : RecordDialogState
    data class Edit(val recordId: String) : RecordDialogState
}

/** State + actions for the 24h Time screen and its record/label dialogs. */
class TimeViewModel(
    private val records: RecordRepository,
    private val labels: LabelRepository,
    private val clock: Clock,
    private val feedback: FeedbackState,
) : ViewModel() {

    val allRecords: StateFlow<List<TimeRecord>> = records.records
    val mainLabels: StateFlow<List<Label>> = labels.mainLabels
    val subLabels: StateFlow<List<Label>> = labels.subLabels

    var viewDateMillis by mutableLongStateOf(Dates.startOfDay(clock.now()))
        private set
    var nowMillis by mutableLongStateOf(clock.now())
        private set

    var dialog by mutableStateOf<RecordDialogState?>(null)
        private set
    var selectedMain by mutableStateOf<Label?>(null)
        private set
    var selectedSub by mutableStateOf<Label?>(null)
        private set

    /**
     * Set after a brand-new record is saved so the screen can scroll to it.
     * Null means no pending scroll (initial load, edits, deletes).
     */
    var scrollTargetRecordId by mutableStateOf<String?>(null)
        private set

    fun consumeScrollTarget() {
        scrollTargetRecordId = null
    }

    init {
        viewModelScope.launch {
            while (true) {
                // Tick once a second so the ongoing record's duration and the
                // ring's "now" edge stay live while the screen is open.
                delay(1_000)
                nowMillis = clock.now()
            }
        }
    }

    // ---------- date navigation ----------

    fun prevDay() {
        viewDateMillis = Dates.addDays(viewDateMillis, -1)
    }

    fun nextDay() {
        viewDateMillis = Dates.addDays(viewDateMillis, 1)
    }

    /** Jump back to the real today, like the Week tab's Today button. */
    fun goToday() {
        nowMillis = clock.now()
        viewDateMillis = Dates.startOfDay(nowMillis)
    }

    fun setViewDate(year: Int, monthZeroBased: Int, day: Int) {
        viewDateMillis = Dates.fromDate(year, monthZeroBased, day)
    }

    // ---------- record dialog ----------

    fun openAddRecord() {
        dialog = RecordDialogState.Add
        selectedMain = null
        selectedSub = null
    }

    fun openEditRecord(id: String) {
        val record = allRecords.value.firstOrNull { it.id == id } ?: return
        dialog = RecordDialogState.Edit(id)
        selectedMain = labels.mainLabels.value.firstOrNull { it.name == record.mainName }
            ?: Label(record.mainName, record.mainColor)
        selectedSub = if (record.subName.isNotEmpty()) {
            labels.subLabels.value.firstOrNull {
                it.name == record.subName && it.parent == record.mainName
            } ?: Label(record.subName, record.subColor, record.mainName)
        } else {
            null
        }
    }

    fun closeRecordDialog() {
        dialog = null
        selectedMain = null
        selectedSub = null
    }

    fun editingRecord(): TimeRecord? {
        val id = (dialog as? RecordDialogState.Edit)?.recordId ?: return null
        return allRecords.value.firstOrNull { it.id == id }
    }

    fun selectMain(label: Label) {
        // A sub-label only belongs to one main label; clear a mismatched one.
        if (selectedMain?.name != label.name) selectedSub = null
        selectedMain = label
    }

    fun selectSub(label: Label) {
        val main = selectedMain
        if (main == null) {
            feedback.notify("Choose a main label first.")
            return
        }
        if (label.parent.isNotEmpty() && label.parent != main.name) return

        // Adopt a legacy unassigned sub-label into the current main.
        selectedSub = if (label.parent.isEmpty()) {
            labels.adoptUnassigned(label.name, main.name) ?: label.copy(parent = main.name)
        } else {
            label
        }
    }

    fun saveRecord(hourText: String, minuteText: String) {
        val main = selectedMain
        if (main == null) {
            feedback.notify("Please choose a main label first.")
            return
        }
        val sub = selectedSub?.takeIf { it.parent == main.name }
        when (val result = RecordTimeInput.resolve(hourText, minuteText, viewDateMillis, clock.now())) {
            is RecordTimeResult.Invalid -> feedback.notify(result.message)
            is RecordTimeResult.Ok -> {
                val editId = (dialog as? RecordDialogState.Edit)?.recordId
                val record = TimeRecord(
                    id = editId ?: UUID.randomUUID().toString(),
                    mainName = main.name,
                    mainColor = main.color,
                    subName = sub?.name ?: "",
                    subColor = sub?.color ?: "",
                    timestamp = result.millis,
                    displayTime = Dates.fullDateTime(result.millis),
                )
                records.upsert(record)
                // Make the ring / "Latest" label reflect the save immediately
                // instead of waiting for the next 30-second tick.
                nowMillis = clock.now()
                // Bring a newly created record into view; edits stay put.
                if (editId == null) scrollTargetRecordId = record.id
                closeRecordDialog()
            }
        }
    }

    fun deleteRecord(id: String) {
        feedback.askConfirm("Delete this record?") { records.delete(id) }
    }

    // ---------- label management (used by the picker dialog) ----------

    fun labelList(kind: LabelKind): List<Label> = labels.labels(kind)

    fun addLabel(kind: LabelKind, name: String, color: String): OpResult =
        labels.add(kind, name, color, parent = selectedMain?.name ?: "")

    fun renameLabel(kind: LabelKind, index: Int, newName: String): OpResult {
        val old = labels.labels(kind).getOrNull(index) ?: return OpResult.Failure("That label no longer exists.")
        val result = labels.rename(kind, index, newName)
        if (result is OpResult.Success) syncRenamed(kind, old, old.copy(name = newName.trim()))
        return result
    }

    fun setLabelColor(kind: LabelKind, index: Int, color: String): OpResult {
        val old = labels.labels(kind).getOrNull(index) ?: return OpResult.Failure("That label no longer exists.")
        val result = labels.setColor(kind, index, color)
        if (result is OpResult.Success) {
            if (kind == LabelKind.Main && selectedMain?.name == old.name) {
                selectedMain = selectedMain?.copy(color = color)
            }
            if (kind == LabelKind.Sub && selectedSub?.name == old.name) {
                selectedSub = selectedSub?.copy(color = color)
            }
        }
        return result
    }

    fun deleteLabel(kind: LabelKind, index: Int) {
        val removed = labels.labels(kind).getOrNull(index) ?: return
        feedback.askConfirm("Delete the label \"${removed.name}\"?") {
            when (val result = labels.delete(kind, index)) {
                is OpResult.Failure -> feedback.notify(result.message)
                OpResult.Success -> syncDeleted(kind, removed)
            }
        }
    }

    private fun syncRenamed(kind: LabelKind, old: Label, new: Label) {
        if (kind == LabelKind.Main) {
            if (selectedMain?.name == old.name) selectedMain = selectedMain?.copy(name = new.name)
            if (selectedSub?.parent == old.name) selectedSub = selectedSub?.copy(parent = new.name)
        }
        if (kind == LabelKind.Sub && selectedSub?.name == old.name && selectedSub?.parent == old.parent) {
            selectedSub = selectedSub?.copy(name = new.name)
        }
    }

    private fun syncDeleted(kind: LabelKind, removed: Label) {
        if (selectedMain?.name == removed.name) selectedMain = null
        if (selectedSub?.name == removed.name) selectedSub = null
        if (kind == LabelKind.Main && selectedSub?.parent == removed.name) selectedSub = null
    }
}
