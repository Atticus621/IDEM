package com.example.idem.data.local

import com.example.idem.core.Dates
import com.example.idem.data.model.AppUsage
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.model.Label
import com.example.idem.data.model.UsageDay
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonCodecTest {

    @Test
    fun labelCodec_distinguishesMissingFromEmpty() {
        assertNull(LabelCodec.parse(null))
        assertEquals(emptyList<Label>(), LabelCodec.parse("[]"))
        assertNull(LabelCodec.parse("not json"))
    }

    @Test
    fun labelCodec_roundTripsParent() {
        val labels = listOf(Label("Study", "#3b82f6"), Label("Class", "#93c5fd", "Study"))
        assertEquals(labels, LabelCodec.parse(LabelCodec.encode(labels)))
    }

    @Test
    fun dailyTasks_normalizeLegacyUnpaddedDates() {
        val raw = JSONArray()
            .put(
                JSONObject()
                    .put("id", "1")
                    .put("name", "Read")
                    .put("completedDates", JSONArray().put("2026-12-5").put("2026-1-2")),
            )
            .toString()
        val tasks = HabitCodec.parseDaily(raw)!!
        assertEquals(setOf("2026-12-05", "2026-01-02"), tasks.single().completedDates)
        assertTrue(tasks.single().completionTimes.isEmpty())
    }

    @Test
    fun dailyTasks_roundTripCompletionTimes() {
        val tasks = listOf(
            com.example.idem.data.model.DailyTask(
                id = "1",
                name = "Read",
                completedDates = setOf("2026-12-05"),
                completionTimes = mapOf("2026-12-05" to 1_765_000_000_000L),
            ),
        )
        val parsed = HabitCodec.parseDaily(HabitCodec.dailyToJson(tasks).toString())!!
        assertEquals(tasks, parsed)
    }

    @Test
    fun dailyTasks_completionTimeWithoutDateListStillCountsAsCompleted() {
        val raw = JSONArray().put(
            JSONObject()
                .put("id", "1")
                .put("name", "Read")
                .put("completionTimes", JSONObject().put("2026-12-5", 1_765_000_000_000L)),
        ).toString()
        val task = HabitCodec.parseDaily(raw)!!.single()
        assertEquals(setOf("2026-12-05"), task.completedDates)
        assertEquals(1_765_000_000_000L, task.completionTimes["2026-12-05"])
    }

    @Test
    fun dailyTasks_roundTripCreatedDate() {
        val tasks = listOf(
            com.example.idem.data.model.DailyTask(
                id = "1",
                name = "Meditate",
                createdDate = "2026-12-06",
            ),
        )
        val parsed = HabitCodec.parseDaily(HabitCodec.dailyToJson(tasks).toString())!!
        assertEquals(tasks, parsed)
    }

    @Test
    fun dailyTasks_legacyTaskWithoutCreatedDateStaysAlwaysVisible() {
        val raw = JSONArray().put(JSONObject().put("id", "1").put("name", "Read")).toString()
        val task = HabitCodec.parseDaily(raw)!!.single()
        assertEquals("", task.createdDate)
    }

    @Test
    fun dailyTasks_legacyDoneFlagMapsToFallbackDate() {
        val raw = JSONArray().put(JSONObject().put("id", "1").put("name", "Read").put("done", true))
        val tasks = HabitCodec.dailyFromJson(raw, legacyDoneDate = "2026-12-5")
        assertEquals(setOf("2026-12-05"), tasks.single().completedDates)
    }

    @Test
    fun eventCodec_mapsHistoricalKeysToClearModelNames() {
        val raw = JSONArray().put(
            JSONObject()
                .put("id", "e1")
                .put("mainName", "课程")
                .put("mainColor", "#3b82f6")
                .put("subName", "数学")
                .put("start", 1000L)
                .put("end", 2000L)
                .put("location", "A101")
                .put("remind", true),
        )
        val event = EventCodec.fromJson(raw).single()
        assertEquals("课程", event.categoryName)
        assertEquals("#3b82f6", event.categoryColor)
        assertEquals("数学", event.title)
        assertEquals("A101", event.location)
        assertTrue(event.remind)
    }

    @Test
    fun eventCodec_roundTripsUsingLegacyKeys() {
        val event = CalendarEvent(
            id = "e1",
            categoryName = "竞赛",
            categoryColor = "#f97316",
            title = "机器人",
            start = 1_000,
            end = 2_000,
            location = "B2",
            remind = true,
        )
        val json = EventCodec.toJson(listOf(event)).getJSONObject(0)
        assertEquals("竞赛", json.getString("mainName"))
        assertEquals("机器人", json.getString("subName"))
        assertEquals(event, EventCodec.fromJson(JSONArray().put(json)).single())
    }

    @Test
    fun backupCodec_roundTripsAllSections() {
        val text = BackupCodec.encode(
            mainLabels = listOf(Label("Study", "#3b82f6")),
            subLabels = listOf(Label("Class", "#93c5fd", "Study")),
            weekLabels = listOf(Label("课程", "#3b82f6")),
            records = emptyList(),
            events = listOf(
                CalendarEvent("e", "课程", "#3b82f6", "Math", 1_000, 2_000),
            ),
            dailyTasks = emptyList(),
            positiveTasks = emptyList(),
            negativeBehaviors = emptyList(),
            usageDays = listOf(
                UsageDay(
                    date = "2026-12-05",
                    totalMillis = 3_600_000L,
                    hourlyMillis = List(24) { if (it == 9) 3_600_000L else 0L },
                    apps = listOf(AppUsage("com.example.app", "Example", 3_600_000L)),
                    updatedAt = 123L,
                ),
            ),
            habitLabels = listOf(Label("Study", "#3b82f6"), Label("Phone", "#ef4444")),
        )
        val snapshot = BackupCodec.decode(text)
        assertEquals(listOf(Label("Study", "#3b82f6")), snapshot.mainLabels)
        assertEquals("Math", snapshot.events.single().title)
        assertEquals("Example", snapshot.usageDays.single().apps.single().label)
        assertEquals(listOf(Label("Study", "#3b82f6"), Label("Phone", "#ef4444")), snapshot.habitLabels)
    }

    @Test
    fun habitCodec_roundTripsCountsTargetsLimitsAndLabels() {
        val daily = com.example.idem.data.model.DailyTask(
            id = "d1",
            name = "Water",
            completedDates = setOf("2026-12-05"),
            completionTimes = mapOf("2026-12-05" to 1_765_000_000_000L),
            createdDate = "2026-12-01",
            target = 3,
            counts = mapOf("2026-12-05" to 4),
            labelName = "Health",
        )
        val positive = com.example.idem.data.model.PositiveTask(
            id = "p1",
            name = "Push-ups",
            done = true,
            createTime = 1_765_000_000_000L,
            finishTime = 1_765_000_100_000L,
            target = 2,
            count = 3,
            labelName = "Exercise",
        )
        val negative = com.example.idem.data.model.NegativeBehavior(
            id = "n1",
            name = "Phone",
            records = listOf(1_765_000_000_000L),
            limit = 2,
            labelName = "Phone",
        )

        assertEquals(
            listOf(daily),
            HabitCodec.parseDaily(HabitCodec.dailyToJson(listOf(daily)).toString()),
        )
        assertEquals(
            listOf(positive),
            HabitCodec.parsePositive(HabitCodec.positiveToJson(listOf(positive)).toString()),
        )
        assertEquals(
            listOf(negative),
            HabitCodec.parseNegative(HabitCodec.negativeToJson(listOf(negative)).toString()),
        )
    }

    @Test
    fun habitCodec_legacyRecordsDefaultToOneAndNoLabel() {
        val daily = HabitCodec.parseDaily(
            """[{"id":"d","name":"Read","completedDates":["2026-12-05"]}]""",
        )!!.single()
        assertEquals(1, daily.target)
        assertTrue(daily.counts.isEmpty())
        assertEquals("", daily.labelName)

        val positive = HabitCodec.parsePositive(
            """[{"id":"p","name":"Goal","done":true}]""",
        )!!.single()
        assertEquals(1, positive.target)
        assertEquals(1, positive.count)
        assertTrue(positive.done)

        val negative = HabitCodec.parseNegative("""[{"id":"n","name":"Phone"}]""")!!.single()
        assertEquals(1, negative.limit)
        assertEquals("", negative.labelName)
    }

    @Test
    fun usageCodec_roundTripsDays() {
        val days = listOf(
            UsageDay(
                date = "2026-12-05",
                totalMillis = 5_400_000L,
                hourlyMillis = List(24) { if (it == 7) 5_400_000L else 0L },
                apps = listOf(
                    AppUsage("com.example.a", "Alpha", 3_600_000L),
                    AppUsage("com.example.b", "Beta", 1_800_000L),
                ),
                updatedAt = 42L,
            ),
        )
        assertEquals(days, UsageCodec.parse(UsageCodec.encode(days)))
    }

    @Test
    fun usageCodec_toleratesMissingHoursAndApps() {
        val raw = """[{"date":"2026-12-05","totalMillis":60000}]"""
        val day = UsageCodec.parse(raw)!!.single()
        assertEquals(24, day.hourlyMillis.size)
        assertTrue(day.apps.isEmpty())
    }

    @Test
    fun backupCodec_rejectsNewerSchema() {
        val e = assertThrows(BackupTooNewException::class.java) {
            BackupCodec.decode("""{"schemaVersion": 999}""")
        }
        assertEquals(999, e.schema)
    }

    @Test
    fun backupCodec_missingLabelsAreNullButPresentEmptyLabelsAreEmpty() {
        val old = BackupCodec.decode("""{"schemaVersion":1,"records":[]}""")
        assertNull(old.mainLabels)
        assertNull(old.weekLabels)
        assertNull(old.habitLabels)

        val empty = BackupCodec.decode(
            """{"schemaVersion":4,"mainLabels":[],"subLabels":[],"weekMainLabels":[]}""",
        )
        assertEquals(emptyList<Label>(), empty.mainLabels)
        assertEquals(emptyList<Label>(), empty.weekLabels)
    }

    @Test
    fun backupCodec_invalidJsonIsReported() {
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode("not json")
        }
    }

    @Test
    fun backupCodec_legacyTimestampFallbacksRemainValid() {
        val text = """{"schemaVersion":2,"records":[{"timestamp":${Dates.fromDate(2026, 11, 5)}}]}"""
        val snapshot = BackupCodec.decode(text)
        assertTrue(snapshot.records.single().id.startsWith("legacy-"))
    }
}
