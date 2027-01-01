package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.CalendarEvent
import io.github.mistyrinka.miria.core.model.PendingCalendarEvent
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveTime
import io.github.mistyrinka.miria.core.model.TodoItem
import io.github.mistyrinka.miria.core.model.ToolDefinition
import io.github.mistyrinka.miria.core.model.ToolRisk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

interface CalendarToolGateway {
    fun hasReadPermission(): Boolean
    fun hasWritePermission(): Boolean
    suspend fun listEvents(startMs: Long, endMs: Long): List<CalendarEvent>
    /** Queues an in-chat confirmation card; MUST NEVER write silently to CalendarContract. */
    suspend fun requestCreateEventConfirmation(draft: PendingCalendarEvent)
}

interface TodoToolGateway {
    suspend fun addTodo(title: String, dueAtMs: Long?, notes: String, explicitTime: Boolean): TodoItem
    suspend fun listTodos(includeDone: Boolean): List<TodoItem>
    suspend fun completeTodo(queryOrId: String): TodoItem?
}

interface ProactiveToolGateway {
    suspend fun updateSettings(transform: (ProactiveSettings) -> ProactiveSettings): ProactiveSettings
}

private val toolsJson = Json { ignoreUnknownKeys = true }

internal fun parseFlexibleIsoToMillis(raw: String?, zone: ZoneId = ZoneId.systemDefault()): Long? {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return null
    runCatching { return Instant.parse(s).toEpochMilli() }
    runCatching { return OffsetDateTime.parse(s).toInstant().toEpochMilli() }
    runCatching { return ZonedDateTime.parse(s).toInstant().toEpochMilli() }
    runCatching { return LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli() }
    runCatching { return LocalDateTime.parse(s.replace(" ", "T")).atZone(zone).toInstant().toEpochMilli() }
    runCatching { return LocalDate.parse(s).atTime(9, 0).atZone(zone).toInstant().toEpochMilli() }
    return null
}

private fun formatEventTime(ms: Long, allDay: Boolean, zone: ZoneId = ZoneId.systemDefault()): String {
    val zdt = Instant.ofEpochMilli(ms).atZone(zone)
    return if (allDay) zdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    else zdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
}

class ListEventsTool(
    private val gateway: CalendarToolGateway,
    private val zone: ZoneId = ZoneId.systemDefault()
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "list_events",
        description = "Read events from the user's system calendar for a range: 'today', 'tomorrow', 'week', or 'YYYY-MM-DD..YYYY-MM-DD'.",
        parametersJsonSchema = """{"type":"object","properties":{"range":{"type":"string","description":"One of 'today', 'tomorrow', 'week', or 'YYYY-MM-DD..YYYY-MM-DD'"}},"required":["range"]}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.hasReadPermission()) {
            return "Calendar permission (READ_CALENDAR) is not granted yet. Ask the user to enable Calendar permission in Settings -> Permissions."
        }
        val obj = runCatching { toolsJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
        val range = obj?.get("range")?.jsonPrimitive?.contentOrNull?.trim()?.lowercase() ?: "today"
        val today = LocalDate.now(zone)
        val (startDate, endDateExclusive) = when {
            range == "today" -> today to today.plusDays(1)
            range == "tomorrow" -> today.plusDays(1) to today.plusDays(2)
            range == "week" -> today to today.plusDays(7)
            range.contains("..") -> {
                val parts = range.split("..")
                val s = runCatching { LocalDate.parse(parts[0].trim()) }.getOrDefault(today)
                val e = runCatching { LocalDate.parse(parts.getOrElse(1) { "" }.trim()).plusDays(1) }.getOrDefault(s.plusDays(1))
                s to e
            }
            else -> {
                val d = runCatching { LocalDate.parse(range) }.getOrDefault(today)
                d to d.plusDays(1)
            }
        }
        val startMs = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = endDateExclusive.atStartOfDay(zone).toInstant().toEpochMilli()
        val events = gateway.listEvents(startMs, endMs)
        if (events.isEmpty()) return "No calendar events found for range '$range'."
        return events.joinToString("\n") { ev ->
            val timeStr = if (ev.allDay) "all-day " + formatEventTime(ev.startMs, true, zone)
            else formatEventTime(ev.startMs, false, zone) + " - " + formatEventTime(ev.endMs, false, zone)
            val loc = if (ev.location.isNotBlank()) " @ ${ev.location}" else ""
            "- ${ev.title} ($timeStr)$loc"
        }
    }
}

class CreateEventTool(
    private val gateway: CalendarToolGateway,
    private val zone: ZoneId = ZoneId.systemDefault()
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "create_event",
        description = "Prepare a calendar event draft and show an in-chat confirmation card so the user can approve adding it to their system calendar. Never creates silently.",
        parametersJsonSchema = """{"type":"object","properties":{"title":{"type":"string"},"start_iso":{"type":"string","description":"ISO-8601 local or offset datetime, e.g. 2027-01-03T14:00"},"end_iso":{"type":"string","description":"Optional ISO-8601 end datetime; defaults to 1 hour after start"},"all_day":{"type":"boolean"},"location":{"type":"string"},"notes":{"type":"string"}},"required":["title","start_iso"]}""",
        risk = ToolRisk.EXTERNAL_ACTION
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val obj = runCatching { toolsJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
            ?: return "Invalid arguments for create_event."
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (title.isBlank()) return "Event title is required."
        val startMs = parseFlexibleIsoToMillis(obj["start_iso"]?.jsonPrimitive?.contentOrNull, zone)
            ?: return "Could not parse start_iso. Use ISO-8601 format like 2027-01-03T14:00."
        val allDay = obj["all_day"]?.jsonPrimitive?.booleanOrNull ?: false
        val endMs = parseFlexibleIsoToMillis(obj["end_iso"]?.jsonPrimitive?.contentOrNull, zone)
            ?: (startMs + if (allDay) 24 * 3_600_000L else 3_600_000L)
        val location = obj["location"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val notes = obj["notes"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

        val draft = PendingCalendarEvent(
            id = UUID.randomUUID().toString(),
            title = title,
            startMs = startMs,
            endMs = endMs,
            allDay = allDay,
            location = location,
            notes = notes
        )
        gateway.requestCreateEventConfirmation(draft)
        return "Confirmation card shown to user for event '$title' at ${formatEventTime(startMs, allDay, zone)}. Wait for the user to tap Confirm on the card; do not say it is already saved."
    }
}

class AddTodoTool(
    private val gateway: TodoToolGateway,
    private val zone: ZoneId = ZoneId.systemDefault()
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "add_todo",
        description = "Add a to-do item or user-requested reminder (e.g. '明天九點提醒我交房租'). If due_iso is provided, Miria will also remind the user via notification.",
        parametersJsonSchema = """{"type":"object","properties":{"title":{"type":"string"},"due_iso":{"type":"string","description":"Optional ISO-8601 datetime or date, e.g. 2027-01-03T09:00"},"notes":{"type":"string"},"has_explicit_time":{"type":"boolean","description":"True if the user specified an exact clock time"}},"required":["title"]}""",
        risk = ToolRisk.LOCAL_WRITE
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val obj = runCatching { toolsJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
            ?: return "Invalid arguments."
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (title.isBlank()) return "Title is required."
        val dueRaw = obj["due_iso"]?.jsonPrimitive?.contentOrNull
        val dueAtMs = parseFlexibleIsoToMillis(dueRaw, zone)
        val explicitTime = obj["has_explicit_time"]?.jsonPrimitive?.booleanOrNull
            ?: (dueRaw != null && (dueRaw.contains("T") || dueRaw.contains(":")))
        val notes = obj["notes"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val created = gateway.addTodo(title, dueAtMs, notes, explicitTime)
        val dueDesc = created.dueAtMs?.let { " (due " + formatEventTime(it, false, zone) + ")" } ?: ""
        return "Saved to-do [${created.id}]: ${created.title}$dueDesc"
    }
}

class ListTodosTool(
    private val gateway: TodoToolGateway,
    private val zone: ZoneId = ZoneId.systemDefault()
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "list_todos",
        description = "List the user's to-do items and reminders.",
        parametersJsonSchema = """{"type":"object","properties":{"include_done":{"type":"boolean"}}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val obj = runCatching { toolsJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
        val includeDone = obj?.get("include_done")?.jsonPrimitive?.booleanOrNull ?: false
        val items = gateway.listTodos(includeDone)
        if (items.isEmpty()) return "No to-do items."
        return items.joinToString("\n") { t ->
            val mark = if (t.isDone) "[done]" else "[open]"
            val due = t.dueAtMs?.let { " (due " + formatEventTime(it, false, zone) + ")" } ?: ""
            "- $mark ${t.title}$due [id=${t.id}]"
        }
    }
}

class CompleteTodoTool(
    private val gateway: TodoToolGateway
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "complete_todo",
        description = "Mark a to-do item as completed by id or matching title.",
        parametersJsonSchema = """{"type":"object","properties":{"query_or_id":{"type":"string"}},"required":["query_or_id"]}""",
        risk = ToolRisk.LOCAL_WRITE
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val obj = runCatching { toolsJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
        val query = obj?.get("query_or_id")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (query.isBlank()) return "query_or_id is required."
        val completed = gateway.completeTodo(query)
            ?: return "No open to-do matched '$query'."
        return "Marked to-do completed: ${completed.title}"
    }
}

class UpdateProactiveSettingsTool(
    private val gateway: ProactiveToolGateway
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "update_proactive_settings",
        description = "Update Miria's proactive push settings when the user asks in chat (e.g. '早上不要提醒我', '一天最多一則', '暫停三天', '開啟行程提醒').",
        parametersJsonSchema = """{"type":"object","properties":{"enabled":{"type":"boolean"},"morning_brief_enabled":{"type":"boolean"},"weather_enabled":{"type":"boolean"},"memory_followup_enabled":{"type":"boolean"},"birthday_enabled":{"type":"boolean"},"calendar_reminder_enabled":{"type":"boolean"},"calendar_lead_minutes":{"type":"integer","enum":[15,30,60]},"qotd_enabled":{"type":"boolean"},"evening_recap_enabled":{"type":"boolean"},"inactivity_checkin_enabled":{"type":"boolean"},"max_per_day":{"type":"integer","minimum":1,"maximum":5},"pause_days":{"type":"integer","description":"0 to resume, 1 for today, 3 for 3 days, 7 for 7 days"},"morning_brief_time":{"type":"string","description":"HH:mm for weekday morning brief"},"quiet_start":{"type":"string","description":"HH:mm"},"quiet_end":{"type":"string","description":"HH:mm"}}}""",
        risk = ToolRisk.LOCAL_WRITE
    )

    private fun parseHHmm(s: String?): ProactiveTime? {
        val parts = s?.trim()?.split(":") ?: return null
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return ProactiveTime(h.coerceIn(0, 23), m.coerceIn(0, 59))
    }

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val obj = runCatching { toolsJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
            ?: return "Invalid arguments."
        val changes = mutableListOf<String>()
        val updated = gateway.updateSettings { cur ->
            var next = cur
            obj["enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(enabled = it); changes += "enabled=$it" }
            obj["morning_brief_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(morningBriefEnabled = it); changes += "morning_brief=$it" }
            obj["weather_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(weatherEnabled = it); changes += "weather=$it" }
            obj["memory_followup_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(memoryFollowupEnabled = it); changes += "memory_followup=$it" }
            obj["birthday_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(birthdayEnabled = it); changes += "birthday=$it" }
            obj["calendar_reminder_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(calendarReminderEnabled = it); changes += "calendar_reminder=$it" }
            obj["calendar_lead_minutes"]?.jsonPrimitive?.intOrNull?.let {
                val lead = when {
                    it <= 15 -> 15
                    it <= 30 -> 30
                    else -> 60
                }
                next = next.copy(calendarLeadMinutes = lead)
                changes += "calendar_lead_minutes=$lead"
            }
            obj["qotd_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(qotdEnabled = it); changes += "qotd=$it" }
            obj["evening_recap_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(eveningRecapEnabled = it); changes += "evening_recap=$it" }
            obj["inactivity_checkin_enabled"]?.jsonPrimitive?.booleanOrNull?.let { next = next.copy(inactivityCheckinEnabled = it); changes += "inactivity_checkin=$it" }
            obj["max_per_day"]?.jsonPrimitive?.intOrNull?.let {
                val cap = it.coerceIn(1, 5)
                next = next.copy(maxPerDay = cap)
                changes += "max_per_day=$cap"
            }
            obj["pause_days"]?.jsonPrimitive?.intOrNull?.let { days ->
                val until = if (days <= 0) null else LocalDate.now().plusDays((days - 1).toLong().coerceAtLeast(0L)).toEpochDay()
                next = next.copy(pausedUntilEpochDay = until)
                changes += if (until == null) "resumed" else "paused_${days}d"
            }
            parseHHmm(obj["morning_brief_time"]?.jsonPrimitive?.contentOrNull)?.let {
                next = next.copy(morningBriefWeekday = it)
                changes += "morning_brief_time=${it.formatHHmm()}"
            }
            parseHHmm(obj["quiet_start"]?.jsonPrimitive?.contentOrNull)?.let {
                next = next.copy(quietHoursWeekdayStart = it)
                changes += "quiet_start=${it.formatHHmm()}"
            }
            parseHHmm(obj["quiet_end"]?.jsonPrimitive?.contentOrNull)?.let {
                next = next.copy(quietHoursWeekdayEnd = it)
                changes += "quiet_end=${it.formatHHmm()}"
            }
            next
        }
        return if (changes.isEmpty()) {
            "No proactive settings were changed."
        } else {
            "Updated proactive settings (" + changes.joinToString(", ") + "). Current max/day=" + updated.maxPerDay + ". Confirm concisely to the user in chat."
        }
    }
}
