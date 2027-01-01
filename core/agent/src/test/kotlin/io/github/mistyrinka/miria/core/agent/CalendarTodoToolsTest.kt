package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.CalendarEvent
import io.github.mistyrinka.miria.core.model.PendingCalendarEvent
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.TodoItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class CalendarTodoToolsTest {

    private val zone = ZoneId.of("Asia/Taipei")

    @Test
    fun listEventsRespectsReadPermissionAndFormatsEvents() = runBlocking {
        var granted = false
        val startMs = ZonedDateTime.of(2027, 1, 2, 14, 0, 0, 0, zone).toInstant().toEpochMilli()
        val gw = object : CalendarToolGateway {
            override fun hasReadPermission() = granted
            override fun hasWritePermission() = false
            override suspend fun listEvents(startMs: Long, endMs: Long) = listOf(
                CalendarEvent("e1", 1L, "Design Review", startMs + 1000L, startMs + 3_600_000L, false, "Room B")
            )
            override suspend fun requestCreateEventConfirmation(draft: PendingCalendarEvent) {}
        }
        val tool = ListEventsTool(gw, zone)
        val denied = tool.execute("""{"range":"today"}""", ToolContext())
        assertTrue(denied.contains("READ_CALENDAR"))

        granted = true
        val ok = tool.execute("""{"range":"today"}""", ToolContext())
        assertTrue(ok.contains("Design Review"))
        assertTrue(ok.contains("Room B"))
    }

    @Test
    fun createEventQueuesConfirmationCardAndNeverWritesSilently() = runBlocking {
        var queued: PendingCalendarEvent? = null
        val gw = object : CalendarToolGateway {
            override fun hasReadPermission() = true
            override fun hasWritePermission() = true
            override suspend fun listEvents(startMs: Long, endMs: Long) = emptyList<CalendarEvent>()
            override suspend fun requestCreateEventConfirmation(draft: PendingCalendarEvent) {
                queued = draft
            }
        }
        val tool = CreateEventTool(gw, zone)
        val out = tool.execute("""{"title":"牙醫回診","start_iso":"2027-01-03T10:30","location":"台北診所"}""", ToolContext())
        assertNotNull(queued)
        assertEquals("牙醫回診", queued!!.title)
        assertEquals("台北診所", queued!!.location)
        assertTrue(out.contains("Confirmation card shown"))
    }

    @Test
    fun todoToolsAddListAndCompleteRoundTrip() = runBlocking {
        val store = mutableListOf<TodoItem>()
        val gw = object : TodoToolGateway {
            override suspend fun addTodo(title: String, dueAtMs: Long?, notes: String, explicitTime: Boolean): TodoItem {
                val item = TodoItem("t" + (store.size + 1), title, dueAtMs, notes, false, null, 1L, null, explicitTime, false)
                store += item
                return item
            }
            override suspend fun listTodos(includeDone: Boolean) = if (includeDone) store.toList() else store.filter { !it.isDone }
            override suspend fun completeTodo(queryOrId: String): TodoItem? {
                val idx = store.indexOfFirst { !it.isDone && (it.id == queryOrId || it.title.contains(queryOrId)) }
                if (idx < 0) return null
                store[idx] = store[idx].copy(isDone = true)
                return store[idx]
            }
        }
        val addTool = AddTodoTool(gw, zone)
        val listTool = ListTodosTool(gw, zone)
        val doneTool = CompleteTodoTool(gw)

        val added = addTool.execute("""{"title":"交房租","due_iso":"2027-01-03T09:00","has_explicit_time":true}""", ToolContext())
        assertTrue(added.contains("交房租"))
        assertEquals(1, store.size)
        assertTrue(store[0].explicitTime)

        val listed = listTool.execute("""{}""", ToolContext())
        assertTrue(listed.contains("交房租"))

        val completed = doneTool.execute("""{"query_or_id":"房租"}""", ToolContext())
        assertTrue(completed.contains("completed"))
        assertTrue(store[0].isDone)
    }

    @Test
    fun updateProactiveSettingsHandlesConversationalChanges() = runBlocking {
        var current = ProactiveSettings()
        val gw = object : ProactiveToolGateway {
            override suspend fun updateSettings(transform: (ProactiveSettings) -> ProactiveSettings): ProactiveSettings {
                current = transform(current)
                return current
            }
        }
        val tool = UpdateProactiveSettingsTool(gw)
        val out = tool.execute(
            """{"morning_brief_enabled":false,"max_per_day":1,"calendar_reminder_enabled":true,"calendar_lead_minutes":15}""",
            ToolContext()
        )
        assertFalse(current.morningBriefEnabled)
        assertEquals(1, current.maxPerDay)
        assertTrue(current.calendarReminderEnabled)
        assertEquals(15, current.calendarLeadMinutes)
        assertTrue(out.contains("Updated proactive settings"))
    }
}
