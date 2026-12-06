package com.example.idem.data.repository

import com.example.idem.core.Clock
import com.example.idem.core.Dates
import com.example.idem.data.local.HabitCodec
import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import com.example.idem.domain.HabitRules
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

    fun addDaily(name: String, target: Int = 1, labelName: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _dailyTasks.value + DailyTask(
            id = newId(),
            name = trimmed,
            createdDate = Dates.dateStr(clock.now()),
            target = target.coerceAtLeast(1),
            labelName = labelName.trim(),
        )
        commitDaily(next)
    }

    /** Adds one completion for today; the count may grow past the target. */
    fun incrementDaily(id: String) {
        val today = Dates.dateStr(clock.now())
        val next = _dailyTasks.value.map {
            if (it.id == id) {
                val count = HabitRules.countOn(it, today) + 1
                it.copy(
                    completedDates = it.completedDates + today,
                    completionTimes = it.completionTimes + (today to clock.now()),
                    counts = it.counts + (today to count),
                )
            } else {
                it
            }
        }
        commitDaily(next)
    }

    /** Removes one completion for today, never below zero. */
    fun decrementDaily(id: String) {
        val today = Dates.dateStr(clock.now())
        val next = _dailyTasks.value.map {
            if (it.id == id) {
                val count = HabitRules.countOn(it, today)
                if (count <= 0) {
                    it
                } else if (count == 1) {
                    it.copy(
                        completedDates = it.completedDates - today,
                        completionTimes = it.completionTimes - today,
                        counts = it.counts - today,
                    )
                } else {
                    it.copy(counts = it.counts + (today to (count - 1)))
                }
            } else {
                it
            }
        }
        commitDaily(next)
    }

    fun updateDaily(id: String, name: String, target: Int, labelName: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _dailyTasks.value.map {
            if (it.id == id) {
                it.copy(name = trimmed, target = target.coerceAtLeast(1), labelName = labelName.trim())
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

    fun addPositive(name: String, target: Int = 1, labelName: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _positiveTasks.value + PositiveTask(
            id = newId(),
            name = trimmed,
            done = false,
            createTime = clock.now(),
            finishTime = null,
            target = target.coerceAtLeast(1),
            labelName = labelName.trim(),
        )
        commitPositive(next)
    }

    /** Adds one completion; extra completions beyond the target still count. */
    fun incrementPositive(id: String) {
        val next = _positiveTasks.value.map {
            if (it.id == id) {
                val count = HabitRules.countOf(it) + 1
                it.copy(
                    count = count,
                    done = count >= HabitRules.targetOf(it),
                    finishTime = clock.now(),
                )
            } else {
                it
            }
        }
        commitPositive(next)
    }

    fun decrementPositive(id: String) {
        val next = _positiveTasks.value.map {
            if (it.id == id) {
                val count = (HabitRules.countOf(it) - 1).coerceAtLeast(0)
                it.copy(
                    count = count,
                    done = count >= HabitRules.targetOf(it),
                    finishTime = if (count == 0) null else it.finishTime,
                )
            } else {
                it
            }
        }
        commitPositive(next)
    }

    fun updatePositive(id: String, name: String, target: Int, labelName: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _positiveTasks.value.map {
            if (it.id == id) {
                val safeTarget = target.coerceAtLeast(1)
                it.copy(
                    name = trimmed,
                    target = safeTarget,
                    done = HabitRules.countOf(it) >= safeTarget,
                    labelName = labelName.trim(),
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

    fun addNegative(name: String, limit: Int = 1, labelName: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        commitNegative(
            _negativeBehaviors.value + NegativeBehavior(
                id = newId(),
                name = trimmed,
                records = emptyList(),
                limit = limit.coerceAtLeast(1),
                labelName = labelName.trim(),
            ),
        )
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

    fun updateNegative(id: String, name: String, limit: Int, labelName: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val next = _negativeBehaviors.value.map {
            if (it.id == id) {
                it.copy(name = trimmed, limit = limit.coerceAtLeast(1), labelName = labelName.trim())
            } else {
                it
            }
        }
        commitNegative(next)
    }

    fun deleteNegative(id: String) {
        commitNegative(_negativeBehaviors.value.filterNot { it.id == id })
    }

    // ---------- habit labels ----------

    /** Keeps habit entries in sync when a habit label is renamed. */
    fun renameLabel(oldName: String, newName: String) {
        if (oldName == newName) return
        commitDaily(
            _dailyTasks.value.map { if (it.labelName == oldName) it.copy(labelName = newName) else it },
        )
        commitPositive(
            _positiveTasks.value.map { if (it.labelName == oldName) it.copy(labelName = newName) else it },
        )
        commitNegative(
            _negativeBehaviors.value.map { if (it.labelName == oldName) it.copy(labelName = newName) else it },
        )
    }

    /** Clears the label from habits after that label is deleted. */
    fun clearLabel(name: String) = renameLabel(name, "")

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
            val created = if (it.createdDate.isEmpty()) {
                it.completedDates.minOrNull() ?: today
            } else {
                it.createdDate
            }
            it.copy(createdDate = created, target = it.target.coerceAtLeast(1))
        }
        commitDaily(migratedDaily)
        commitPositive(positive.map { it.copy(target = it.target.coerceAtLeast(1)) })
        commitNegative(negative.map { it.copy(limit = it.limit.coerceAtLeast(1)) })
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
