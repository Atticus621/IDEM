package com.example.idem.data.service

import com.example.idem.FakeReminderGateway
import com.example.idem.InMemoryKeyValueStore
import com.example.idem.core.Dates
import com.example.idem.data.local.EventCodec
import com.example.idem.data.model.CalendarEvent
import com.example.idem.data.model.Defaults
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.ScheduleRepository
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleServiceTest {

    private val day = Dates.fromDate(2026, 11, 5)
    private val labels = LabelRepository(InMemoryKeyValueStore())
    private val schedule = ScheduleRepository(InMemoryKeyValueStore(), FakeReminderGateway())
    private val service = ScheduleService(schedule, labels)

    private val exported = CalendarEvent(
        id = "old",
        categoryName = "课程",
        categoryColor = "#3b82f6",
        title = "Math",
        start = Dates.atTime(day, 8, 0),
        end = Dates.atTime(day, 9, 0),
    )

    @Test
    fun importJson_bareArray_appendsWithFreshIds() {
        val text = EventCodec.toJson(listOf(exported)).toString()
        assertEquals(1, service.importJson(text))
        val imported = schedule.events.value.single()
        assertEquals("Math", imported.title)
        assertNotEquals("old", imported.id)
    }

    @Test
    fun importJson_fullBackupObject_readsCalendarEvents() {
        val text = JSONObject()
            .put("calendarEvents", EventCodec.toJson(listOf(exported)))
            .toString()
        assertEquals(1, service.importJson(text))
        assertEquals(1, schedule.events.value.size)
    }

    @Test
    fun importJson_invalidText_isReportedAsMinusOne() {
        assertEquals(-1, service.importJson("not json"))
    }

    @Test
    fun importIcs_mapsCategoryToExistingWeekLabelColor() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            DTSTART:20261205T080000
            DTEND:20261205T090000
            SUMMARY:Math
            CATEGORIES:课程
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
        assertEquals(1, service.importIcs(ics))
        val imported = schedule.events.value.single()
        val expectedColor = Defaults.weekMainLabels.first { it.name == "课程" }.color
        assertEquals(expectedColor, imported.categoryColor)
        assertEquals("Math", imported.title)
    }

    @Test
    fun exportJsonAndIcs_reflectCurrentEvents() {
        schedule.upsert(exported)
        assertTrue(service.exportJson().contains("Math"))
        assertTrue(service.exportIcs().contains("SUMMARY:Math"))
    }
}
