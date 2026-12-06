package com.example.idem.data.repository

import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.local.HabitCodec
import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/** Single owner of daily tasks, one-time goals and negative habits. */
class HabitRepository(
    private val store: KeyValueStore,
    private val clock: Clock,
) {

    private val _dailyTasks = MutableStateFlow(
        HabitCodec.parseDaily(store.getString(StoreKeys.DAILY_TASKS)) ?: emptyList(),
    )
    private val _positiveTasks = MutableStateFlow(
        HabitCodec.parsePositive(store.getString(StoreKeys.POSITIVE_TASKS)) ?: emptyList(),
    )
    private val _negativeBehaviors = MutableStateFlow(
        HabitCodec.parseNegative(store.getString(StoreKeys.NEGATIVE_BEHAVIORS)) ?: emptyList(),
    )

    val dailyTasks: StateFlow<List<DailyTask>> = _dailyTasks.asStateFlow()
    val positiveTasks: StateFlow<List<PositiveTask>> = _positiveTasks.asStateFlow()
    val negativeBehaviors: StateFlow<List<NegativeBehavior>> = _negativeBehaviors.asStateFlow()

    // ---------- daily ----------

    fun addDaily(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _dailyTasks.value + DailyTask(
            id = newId(),
            name = trimmed,
            createdDate = Dates.dateStr(clock.now()),
        )
        commitDaily(next)
    }

    fun toggleDaily(id: String) {
        val today = Dates.dateStr(clock.now())
        val next = _dailyTasks.value.map {
            if (it.id == id) {
                if (today in it.completedDates) {
                    it.copy(
                        completedDates = it.completedDates - today,
                        completionTimes = it.completionTimes - today,
                    )
                } else {
                    it.copy(
                        completedDates = it.completedDates + today,
                        completionTimes = it.completionTimes + (today to clock.now()),
                    )
                }
            } else {
                it
            }
        }
        commitDaily(next)
    }

    fun deleteDaily(id: String) {
        commitDaily(_dailyTasks.value.filterNot { it.id == id })
    }

    // ---------- positive ----------

    fun addPositive(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _positiveTasks.value + PositiveTask(
            id = newId(),
            name = trimmed,
            done = false,
            createTime = clock.now(),
            finishTime = null,
        )
        commitPositive(next)
    }

    fun togglePositive(id: String) {
        val next = _positiveTasks.value.map {
            if (it.id == id) {
                it.copy(
                    done = !it.done,
                    finishTime = if (!it.done) clock.now() else null,
                )
            } else {
                it
            }
        }
        commitPositive(next)
    }

    fun deletePositive(id: String) {
        commitPositive(_positiveTasks.value.filterNot { it.id == id })
    }

    // ---------- negative ----------

    fun addNegative(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        commitNegative(_negativeBehaviors.value + NegativeBehavior(newId(), trimmed, emptyList()))
    }

    fun addNegativeRecord(id: String) {
        val next = _negativeBehaviors.value.map {
            if (it.id == id) it.copy(records = it.records + clock.now()) else it
        }
        commitNegative(next)
    }

    fun undoNegativeRecord(id: String) {
        val next = _negativeBehaviors.value.map {
            if (it.id == id && it.records.isNotEmpty()) it.copy(records = it.records.dropLast(1)) else it
        }
        commitNegative(next)
    }

    fun deleteNegative(id: String) {
        commitNegative(_negativeBehaviors.value.filterNot { it.id == id })
    }

    // ---------- bulk (backup / clear) ----------

    fun replaceAll(
        daily: List<DailyTask>,
        positive: List<PositiveTask>,
        negative: List<NegativeBehavior>,
    ) {
        // Old backups have no createdDate. Anchor each task to its earliest
        // completion (or today) so imported history is not retroactively
        // marked incomplete.
        val today = Dates.dateStr(clock.now())
        val migratedDaily = daily.map {
            if (it.createdDate.isEmpty()) {
                it.copy(createdDate = it.completedDates.minOrNull() ?: today)
            } else {
                it
            }
        }
        commitDaily(migratedDaily)
        commitPositive(positive)
        commitNegative(negative)
    }

    private fun commitDaily(list: List<DailyTask>) {
        store.putString(
            StoreKeys.DAILY_TASKS,
            HabitCodec.encodeDaily(list, Dates.dateStr(clock.now())),
        )
        _dailyTasks.value = list
    }

    private fun commitPositive(list: List<PositiveTask>) {
        store.putString(StoreKeys.POSITIVE_TASKS, HabitCodec.encodePositive(list))
        _positiveTasks.value = list
    }

    private fun commitNegative(list: List<NegativeBehavior>) {
        store.putString(StoreKeys.NEGATIVE_BEHAVIORS, HabitCodec.encodeNegative(list))
        _negativeBehaviors.value = list
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
