package com.example.idem.data.repository

import com.example.idem.FakeClock
import com.example.idem.InMemoryKeyValueStore
import com.example.idem.core.Dates
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.model.TimeRecord
import com.example.idem.data.model.UsageDay
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryTest {

    private val day = Dates.fromDate(2026, 11, 5)

    private fun record(id: String, at: Long) = TimeRecord(
        id = id,
        mainName = "Study",
        mainColor = "#3b82f6",
        subName = "",
        subColor = "",
        timestamp = at,
        displayTime = Dates.fullDateTime(at),
    )

    @Test
    fun recordRepository_sortsAndUpdatesById() {
        val store = InMemoryKeyValueStore()
        val repo = RecordRepository(store)

        repo.upsert(record("b", Dates.atTime(day, 9, 0)))
        repo.upsert(record("a", Dates.atTime(day, 8, 0)))
        assertEquals(listOf("a", "b"), repo.records.value.map { it.id })

        repo.upsert(record("a", Dates.atTime(day, 10, 0)))
        assertEquals(2, repo.records.value.size)
        val updated = repo.records.value.first { it.id == "a" }
        assertEquals("10:00", Dates.hhmm(updated.timestamp))

        val reloaded = RecordRepository(store)
        assertEquals(repo.records.value, reloaded.records.value)
    }

    @Test
    fun habitRepository_incrementUsesPaddedIsoDate() {
        val clock = FakeClock(Dates.atTime(day, 12, 0))
        val store = InMemoryKeyValueStore()
        val repo = HabitRepository(store, clock)

        repo.addDaily("Read")
        assertEquals("2026-12-05", repo.dailyTasks.value.single().createdDate)
        val id = repo.dailyTasks.value.single().id
        repo.incrementDaily(id)
        assertEquals(setOf("2026-12-05"), repo.dailyTasks.value.single().completedDates)
        assertEquals(
            mapOf("2026-12-05" to clock.now()),
            repo.dailyTasks.value.single().completionTimes,
        )
        assertEquals(mapOf("2026-12-05" to 1), repo.dailyTasks.value.single().counts)

        repo.decrementDaily(id)
        assertTrue(repo.dailyTasks.value.single().completedDates.isEmpty())
        assertTrue(repo.dailyTasks.value.single().completionTimes.isEmpty())
        assertTrue(repo.dailyTasks.value.single().counts.isEmpty())
    }

    @Test
    fun habitRepository_countsCanExceedTargetAndFieldsAreEditable() {
        val clock = FakeClock(Dates.atTime(day, 12, 0))
        val repo = HabitRepository(InMemoryKeyValueStore(), clock)

        repo.addDaily("Water", target = 3, labelName = "Health")
        val daily = repo.dailyTasks.value.single()
        assertEquals(3, daily.target)
        assertEquals("Health", daily.labelName)
        repeat(4) { repo.incrementDaily(daily.id) }
        assertEquals(4, repo.dailyTasks.value.single().counts["2026-12-05"])
        repo.decrementDaily(daily.id)
        assertEquals(3, repo.dailyTasks.value.single().counts["2026-12-05"])

        repo.updateDaily(daily.id, "Water 2", target = 2, labelName = "Study")
        val edited = repo.dailyTasks.value.single()
        assertEquals("Water 2", edited.name)
        assertEquals(2, edited.target)
        assertEquals("Study", edited.labelName)

        repo.addPositive("Push-ups", target = 2, labelName = "Exercise")
        val goal = repo.positiveTasks.value.single()
        repeat(3) { repo.incrementPositive(goal.id) }
        assertEquals(3, repo.positiveTasks.value.single().count)
        assertTrue(repo.positiveTasks.value.single().done)
        repo.decrementPositive(goal.id)
        assertEquals(2, repo.positiveTasks.value.single().count)
        assertTrue(repo.positiveTasks.value.single().done)

        repo.updatePositive(goal.id, "Push-ups!", target = 5, labelName = "Health")
        assertEquals(5, repo.positiveTasks.value.single().target)
        assertTrue(!repo.positiveTasks.value.single().done)
        assertEquals("Health", repo.positiveTasks.value.single().labelName)

        repo.addNegative("Phone", limit = 2, labelName = "Phone")
        assertEquals(2, repo.negativeBehaviors.value.single().limit)
        assertEquals("Phone", repo.negativeBehaviors.value.single().labelName)
        repo.updateNegative(repo.negativeBehaviors.value.single().id, "Phone use", 1, "Study")
        assertEquals("Phone use", repo.negativeBehaviors.value.single().name)
        assertEquals(1, repo.negativeBehaviors.value.single().limit)
    }

    @Test
    fun habitRepository_labelRenameAndDeleteStayInSync() {
        val repo = HabitRepository(
            InMemoryKeyValueStore(),
            FakeClock(Dates.atTime(day, 12, 0)),
        )
        repo.addDaily("Read", labelName = "Study")
        repo.addPositive("Run", labelName = "Study")
        repo.addNegative("Phone", labelName = "Study")

        repo.renameLabel("Study", "Focus")
        assertEquals("Focus", repo.dailyTasks.value.single().labelName)
        assertEquals("Focus", repo.positiveTasks.value.single().labelName)
        assertEquals("Focus", repo.negativeBehaviors.value.single().labelName)

        repo.clearLabel("Focus")
        assertEquals("", repo.dailyTasks.value.single().labelName)
        assertEquals("", repo.positiveTasks.value.single().labelName)
        assertEquals("", repo.negativeBehaviors.value.single().labelName)
    }

    @Test
    fun habitRepository_normalizesLegacyDateKeysOnLoad() {
        val raw = JSONObject().put(
            "tasks",
            JSONArray().put(
                JSONObject()
                    .put("id", "1")
                    .put("name", "Read")
                    .put("completedDates", JSONArray().put("2026-12-5")),
            ),
        ).toString()
        val repo = HabitRepository(
            InMemoryKeyValueStore(mapOf(StoreKeys.DAILY_TASKS to raw)),
            FakeClock(Dates.atTime(day, 12, 0)),
        )
        assertEquals(setOf("2026-12-05"), repo.dailyTasks.value.single().completedDates)
    }

    @Test
    fun habitRepository_replaceAllBackfillsMissingCreatedDate() {
        val clock = FakeClock(Dates.atTime(day, 12, 0))
        val repo = HabitRepository(InMemoryKeyValueStore(), clock)

        repo.replaceAll(
            daily = listOf(
                com.example.idem.data.model.DailyTask(
                    id = "1",
                    name = "Read",
                    completedDates = setOf("2026-12-03"),
                ),
                com.example.idem.data.model.DailyTask(id = "2", name = "Meditate"),
            ),
            positive = emptyList(),
            negative = emptyList(),
        )

        assertEquals("2026-12-03", repo.dailyTasks.value[0].createdDate)
        assertEquals("2026-12-05", repo.dailyTasks.value[1].createdDate)
    }

    @Test
    fun habitRepository_positiveAndNegativeWorkflows() {
        val clock = FakeClock(Dates.atTime(day, 12, 0))
        val repo = HabitRepository(InMemoryKeyValueStore(), clock)

        repo.addPositive("Finish report")
        val goal = repo.positiveTasks.value.single()
        repo.incrementPositive(goal.id)
        assertTrue(repo.positiveTasks.value.single().done)
        assertEquals(1, repo.positiveTasks.value.single().count)
        assertEquals(clock.now(), repo.positiveTasks.value.single().finishTime)

        repo.addNegative("Late night")
        val habit = repo.negativeBehaviors.value.single()
        repo.addNegativeRecord(habit.id)
        repo.addNegativeRecord(habit.id)
        assertEquals(2, repo.negativeBehaviors.value.single().records.size)
        repo.undoNegativeRecord(habit.id)
        assertEquals(1, repo.negativeBehaviors.value.single().records.size)
    }

    @Test
    fun usageRepository_upsertsByDateAndPersists() {
        val store = InMemoryKeyValueStore()
        val repo = UsageRepository(store)

        repo.upsert(UsageDay(date = "2026-12-05", totalMillis = 100L))
        repo.upsert(UsageDay(date = "2026-12-05", totalMillis = 200L))
        repo.upsert(UsageDay(date = "2026-12-06", totalMillis = 50L))

        assertEquals(2, repo.days.value.size)
        assertEquals(200L, repo.day("2026-12-05")?.totalMillis)
        assertEquals(listOf("2026-12-05", "2026-12-06"), repo.days.value.map { it.date })

        val reloaded = UsageRepository(store)
        assertEquals(repo.days.value, reloaded.days.value)
    }

    @Test
    fun usageRepository_keepsOldTimestampWhenValuesDoNotChange() {
        val repo = UsageRepository(InMemoryKeyValueStore())
        repo.upsert(UsageDay(date = "2026-12-05", totalMillis = 100L, updatedAt = 1L))
        repo.upsert(UsageDay(date = "2026-12-05", totalMillis = 100L, updatedAt = 99L))

        assertEquals(1L, repo.day("2026-12-05")?.updatedAt)
    }

    @Test
    fun usageRepository_neverShrinksAStoredDay() {
        val repo = UsageRepository(InMemoryKeyValueStore())
        repo.upsert(UsageDay(date = "2026-12-05", totalMillis = 100L))
        repo.upsert(UsageDay(date = "2026-12-05", totalMillis = 50L))
        assertEquals(100L, repo.day("2026-12-05")?.totalMillis)

        repo.upsert(UsageDay(date = "2026-12-05", totalMillis = 200L))
        assertEquals(200L, repo.day("2026-12-05")?.totalMillis)
    }

    @Test
    fun scheduleRepository_schedulesAndCancelsRemindersOnEveryWrite() {
        val reminders = FakeReminderListGateway()
        val repo = ScheduleRepository(InMemoryKeyValueStore(), reminders)
        val event = CalendarEvent(
            id = "e1",
            categoryName = "课程",
            categoryColor = "#3b82f6",
            title = "Math",
            start = Dates.atTime(day, 8, 0),
            end = Dates.atTime(day, 9, 0),
            remind = true,
        )

        repo.upsert(event)
        assertEquals(listOf("e1"), reminders.scheduled.map { it.id })

        repo.delete("e1")
        assertEquals(listOf("e1"), reminders.cancelled)
        assertTrue(repo.events.value.isEmpty())
    }

    @Test
    fun scheduleRepository_clearCancelsAllOldEvents() {
        val reminders = FakeReminderListGateway()
        val repo = ScheduleRepository(InMemoryKeyValueStore(), reminders)
        repo.upsert(
            CalendarEvent("e1", "课程", "#3b82f6", "A", Dates.atTime(day, 8, 0), Dates.atTime(day, 9, 0)),
        )
        repo.upsert(
            CalendarEvent("e2", "课程", "#3b82f6", "B", Dates.atTime(day, 10, 0), Dates.atTime(day, 11, 0)),
        )
        repo.clear()
        assertEquals(setOf("e1", "e2"), reminders.cancelled.toSet())
    }

    private class FakeReminderListGateway : ReminderGateway {
        val scheduled = mutableListOf<CalendarEvent>()
        val cancelled = mutableListOf<String>()
        override fun schedule(event: CalendarEvent) {
            scheduled += event
        }

        override fun cancel(eventId: String) {
            cancelled += eventId
        }
    }
}
