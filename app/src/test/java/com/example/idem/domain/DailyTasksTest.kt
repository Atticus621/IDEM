package com.example.idem.domain

import com.example.idem.data.model.DailyTask
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyTasksTest {

    private val legacy = DailyTask("legacy", "Read")
    private val createdToday = DailyTask("new", "Meditate", createdDate = "2026-12-06")
    private val tasks = listOf(legacy, createdToday)

    @Test
    fun taskCreatedToday_isHiddenOnEarlierDays() {
        assertEquals(
            listOf(legacy),
            DailyTasks.forDate(tasks, "2026-12-05"),
        )
    }

    @Test
    fun taskCreatedToday_showsTodayAndLater() {
        assertEquals(tasks, DailyTasks.forDate(tasks, "2026-12-06"))
        assertEquals(tasks, DailyTasks.forDate(tasks, "2026-12-07"))
    }

    @Test
    fun legacyTaskWithoutCreatedDate_staysVisibleEverywhere() {
        assertEquals(listOf(legacy), DailyTasks.forDate(listOf(legacy), "2020-01-01"))
    }
}
