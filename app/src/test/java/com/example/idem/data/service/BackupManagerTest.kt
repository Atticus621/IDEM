package com.example.idem.data.service

import com.example.idem.FakeClock
import com.example.idem.FakeReminderGateway
import com.example.idem.InMemoryKeyValueStore
import com.example.idem.core.Dates
import com.example.idem.data.local.BackupCodec
import com.example.idem.data.model.AppUsage
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.model.Label
import com.example.idem.data.model.LabelKind
import com.example.idem.data.model.TimeRecord
import com.example.idem.data.model.UsageDay
import com.example.idem.data.repository.HabitRepository
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.OpResult
import com.example.idem.data.repository.RecordRepository
import com.example.idem.data.repository.ScheduleRepository
import com.example.idem.data.repository.UsageRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    private val day = Dates.fromDate(2026, 11, 5)
    private val clock = FakeClock(Dates.atTime(day, 12, 0))
    private val store = InMemoryKeyValueStore()
    private val reminders = FakeReminderGateway()
    private val labels = LabelRepository(store)
    private val records = RecordRepository(store)
    private val schedule = ScheduleRepository(store, reminders)
    private val habits = HabitRepository(store, clock)
    private val usage = UsageRepository(store)
    private val manager = BackupManager(labels, records, schedule, habits, usage)

    @Test
    fun exportThenImport_restoresEverySection() {
        records.upsert(
            TimeRecord("r1", "Study", "#3b82f6", "", "", Dates.atTime(day, 8, 0), "x"),
        )
        schedule.upsert(
            CalendarEvent("e1", "课程", "#3b82f6", "Math", Dates.atTime(day, 9, 0), Dates.atTime(day, 10, 0)),
        )
        habits.addDaily("Read")
        usage.upsert(
            UsageDay(
                date = "2026-12-05",
                totalMillis = 3_600_000L,
                apps = listOf(AppUsage("com.example.a", "Alpha", 3_600_000L)),
            ),
        )
        assertEquals(OpResult.Success, labels.add(LabelKind.WeekCategory, "社团", "#000000"))
        assertEquals(OpResult.Success, labels.add(LabelKind.Habit, "Focus", "#000000"))

        val backup = manager.export()
        manager.clearAll()

        assertTrue(records.records.value.isEmpty())
        assertTrue(schedule.events.value.isEmpty())
        assertTrue(habits.dailyTasks.value.isEmpty())
        assertTrue(usage.days.value.isEmpty())
        assertEquals(com.example.idem.data.model.Defaults.mainLabels, labels.mainLabels.value)

        assertEquals(OpResult.Success, manager.import(backup))
        assertEquals("r1", records.records.value.single().id)
        assertEquals("Math", schedule.events.value.single().title)
        assertEquals("Read", habits.dailyTasks.value.single().name)
        assertTrue(labels.weekLabels.value.any { it.name == "社团" })
        assertTrue(labels.habitLabels.value.any { it.name == "Focus" })
        assertEquals("Alpha", usage.days.value.single().apps.single().label)
    }

    @Test
    fun importNewerSchema_failsWithoutChangingData() {
        records.upsert(
            TimeRecord("r1", "Study", "#3b82f6", "", "", Dates.atTime(day, 8, 0), "x"),
        )
        val before = records.records.value

        val result = manager.import("""{"schemaVersion":999,"records":[]}""")
        assertTrue(result is OpResult.Failure)
        assertEquals(before, records.records.value)
    }

    @Test
    fun importWithPresentEmptyLabels_keepsLabelsEmpty() {
        val backup = BackupCodec.encode(
            mainLabels = emptyList(),
            subLabels = emptyList(),
            weekLabels = emptyList(),
            records = emptyList(),
            events = emptyList(),
            dailyTasks = emptyList(),
            positiveTasks = emptyList(),
            negativeBehaviors = emptyList(),
            usageDays = emptyList(),
        )
        assertEquals(OpResult.Success, manager.import(backup))
        assertEquals(emptyList<Label>(), labels.mainLabels.value)
        assertEquals(emptyList<Label>(), labels.subLabels.value)
        assertEquals(emptyList<Label>(), labels.weekLabels.value)
        assertEquals(emptyList<Label>(), labels.habitLabels.value)
    }

    @Test
    fun malformedBackup_failsWithoutChangingData() {
        habits.addDaily("Read")
        val result = manager.import("not json")
        assertTrue(result is OpResult.Failure)
        assertEquals("Read", habits.dailyTasks.value.single().name)
    }
}
