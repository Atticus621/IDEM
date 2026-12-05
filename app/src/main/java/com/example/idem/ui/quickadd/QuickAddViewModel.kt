package com.example.idem.ui.quickadd

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.model.Label
import com.example.idem.data.model.TimeRecord
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.RecordRepository
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

/**
 * State for the small lock-screen quick-add window.
 *
 * Deliberately tiny: pick a main label, optionally a sub-label, save "now".
 * The main app keeps the full edit experience.
 */
class QuickAddViewModel(
    private val records: RecordRepository,
    private val labels: LabelRepository,
    private val clock: Clock,
) : ViewModel() {

    val mainLabels: StateFlow<List<Label>> = labels.mainLabels
    val subLabels: StateFlow<List<Label>> = labels.subLabels

    var selectedMain by mutableStateOf<Label?>(null)
        private set
    var selectedSub by mutableStateOf<Label?>(null)
        private set

    fun selectMain(label: Label) {
        if (selectedMain?.name != label.name) selectedSub = null
        selectedMain = label
    }

    /** Tapping the selected sub-label again clears it. */
    fun selectSub(label: Label) {
        val main = selectedMain ?: return
        if (label.parent.isNotEmpty() && label.parent != main.name) return
        selectedSub = if (
            selectedSub?.name == label.name && selectedSub?.parent == label.parent
        ) {
            null
        } else {
            label
        }
    }

    fun nowLabel(): String = Dates.hhmm(clock.now())

    /** Saves the record at the current moment; null when no main label picked. */
    fun saveNow(): TimeRecord? {
        val main = selectedMain ?: return null
        val sub = selectedSub?.takeIf { it.parent == main.name }
        val now = clock.now()
        val record = TimeRecord(
            id = UUID.randomUUID().toString(),
            mainName = main.name,
            mainColor = main.color,
            subName = sub?.name ?: "",
            subColor = sub?.color ?: "",
            timestamp = now,
            displayTime = Dates.fullDateTime(now),
        )
        records.upsert(record)
        return record
    }
}
