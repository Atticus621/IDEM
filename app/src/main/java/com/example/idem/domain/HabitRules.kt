package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask

/**
 * Pure progress rules shared by the repositories and the Habits screen.
 *
 * Counts are intentionally open-ended for positive habits: reaching the
 * target marks the item complete but further taps keep increasing the count.
 * Negative habits use a per-day limit derived from the stored timestamps.
 */
object HabitRules {

    fun targetOf(task: DailyTask): Int = task.target.coerceAtLeast(1)

    /** Completed count for [dateStr]; legacy date-only history counts as one. */
    fun countOn(task: DailyTask, dateStr: String): Int {
        val stored = task.counts[dateStr] ?: 0
        return if (stored > 0 || dateStr !in task.completedDates) stored else 1
    }

    fun isComplete(task: DailyTask, dateStr: String): Boolean =
        countOn(task, dateStr) >= targetOf(task)

    fun targetOf(task: PositiveTask): Int = task.target.coerceAtLeast(1)

    /** Legacy `done` records (before counts existed) count as one full target. */
    fun countOf(task: PositiveTask): Int =
        if (task.count > 0 || !task.done) task.count else targetOf(task)

    fun isComplete(task: PositiveTask): Boolean = countOf(task) >= targetOf(task)

    fun limitOf(behavior: NegativeBehavior): Int = behavior.limit.coerceAtLeast(1)

    /** Records made on the local day starting at [dayStart]. */
    fun countOn(behavior: NegativeBehavior, dayStart: Long): Int {
        val dayEnd = Dates.addDays(dayStart, 1)
        return behavior.records.count { it >= dayStart && it < dayEnd }
    }

    fun isOverLimit(behavior: NegativeBehavior, dayStart: Long): Boolean =
        countOn(behavior, dayStart) > limitOf(behavior)
}
