package com.example.idem.domain

import com.example.idem.core.Dates
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitRulesTest {

    private val date = "2026-12-05"

    @Test
    fun daily_legacyDateOnlyHistoryCountsAsOne() {
        val task = DailyTask(
            id = "1",
            name = "Read",
            completedDates = setOf(date),
            target = 1,
        )
        assertEquals(1, HabitRules.countOn(task, date))
        assertTrue(HabitRules.isComplete(task, date))
    }

    @Test
    fun daily_countCanExceedTargetAndStoredCountWins() {
        val task = DailyTask(
            id = "1",
            name = "Water",
            completedDates = setOf(date),
            target = 3,
            counts = mapOf(date to 4),
        )
        assertEquals(4, HabitRules.countOn(task, date))
        assertTrue(HabitRules.isComplete(task, date))

        val partiallyDone = task.copy(counts = mapOf(date to 2))
        assertEquals(2, HabitRules.countOn(partiallyDone, date))
        assertFalse(HabitRules.isComplete(partiallyDone, date))
    }

    @Test
    fun positive_legacyDoneFlagCountsAsFullTarget() {
        val legacy = PositiveTask("1", "Goal", done = true, createTime = 0, finishTime = null, target = 2)
        assertEquals(2, HabitRules.countOf(legacy))
        assertTrue(HabitRules.isComplete(legacy))

        val open = PositiveTask("2", "Goal", done = false, createTime = 0, finishTime = null)
        assertEquals(0, HabitRules.countOf(open))
        assertFalse(HabitRules.isComplete(open))
    }

    @Test
    fun negative_countsOnlyRecordsOnTheGivenLocalDay() {
        val today = Dates.startOfDay(Dates.fromDate(2026, 11, 5))
        val yesterday = Dates.addDays(today, -1)
        val behavior = NegativeBehavior(
            id = "1",
            name = "Phone",
            records = listOf(
                Dates.atTime(yesterday, 22, 0),
                Dates.atTime(today, 9, 0),
                Dates.atTime(today, 20, 0),
            ),
            limit = 1,
        )

        assertEquals(2, HabitRules.countOn(behavior, today))
        assertEquals(1, HabitRules.countOn(behavior, yesterday))
        assertTrue(HabitRules.isOverLimit(behavior, today))
        assertFalse(HabitRules.isOverLimit(behavior, yesterday))
        assertEquals(1, HabitRules.limitOf(behavior.copy(limit = 0)))
    }
}
