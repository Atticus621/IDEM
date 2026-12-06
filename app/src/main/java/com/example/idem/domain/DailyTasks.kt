package com.example.idem.domain

import com.example.idem.data.model.DailyTask

/**
 * Rules for which daily tasks apply to a given day.
 *
 * A task is born on its [DailyTask.createdDate]; adding a task today must not
 * retroactively make earlier days incomplete. Legacy tasks have an empty
 * createdDate and stay visible on every day so no history is hidden.
 */
object DailyTasks {

    fun forDate(tasks: List<DailyTask>, dateStr: String): List<DailyTask> =
        tasks.filter { it.appliesOn(dateStr) }

    /** Date keys are canonical padded ISO strings, so lexical order is date order. */
    fun DailyTask.appliesOn(dateStr: String): Boolean =
        createdDate.isEmpty() || createdDate <= dateStr
}
