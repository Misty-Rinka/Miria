package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.CapturedNotification
import io.github.mistyrinka.miria.core.model.PendingTodoSuggestion
import io.github.mistyrinka.miria.core.model.ToolDefinition
import io.github.mistyrinka.miria.core.model.ToolRisk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit

interface NotificationToolGateway {
    fun isListenerEnabled(): Boolean
    suspend fun listRecent(appQuery: String?, sinceMs: Long, limit: Int = 40): List<CapturedNotification>
    /** Shows an in-chat confirmation card to suggest a to-do; NEVER auto-creates a to-do. */
    suspend fun suggestTodoFromNotification(suggestion: PendingTodoSuggestion)
}

private val notifJson = Json { ignoreUnknownKeys = true }

internal fun parseSinceToMillis(since: String?, nowMs: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Long {
    val s = since?.trim()?.lowercase().orEmpty()
    val todayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
    return when {
        s.isBlank() || s == "today" -> todayStart
        s == "yesterday" -> LocalDate.now(zone).minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        s.endsWith("h") -> nowMs - TimeUnit.HOURS.toMillis((s.dropLast(1).toLongOrNull() ?: 24L).coerceIn(1L, 168L))
        s.endsWith("d") -> nowMs - TimeUnit.DAYS.toMillis((s.dropLast(1).toLongOrNull() ?: 1L).coerceIn(1L, 7L))
        else -> parseFlexibleIsoToMillis(s, zone) ?: todayStart
    }
}

class ListRecentNotificationsTool(
    private val gateway: NotificationToolGateway,
    private val zone: ZoneId = ZoneId.systemDefault()
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "list_recent_notifications",
        description = "List recent on-device captured notifications from allowlisted apps. Optional filters: app name/package, since ('today', 'yesterday', '12h', '24h', '3d').",
        parametersJsonSchema = """{"type":"object","properties":{"app":{"type":"string","description":"Optional app name or package filter"},"since":{"type":"string","description":"Optional window: 'today', 'yesterday', '12h', '24h', '3d'"}}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.isListenerEnabled()) {
            return "Notification access is not enabled yet. Ask the user to enable it in Settings -> Notifications (all processing stays on-device)."
        }
        val obj = runCatching { notifJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
        val app = obj?.get("app")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val since = obj?.get("since")?.jsonPrimitive?.contentOrNull
        val sinceMs = parseSinceToMillis(since, System.currentTimeMillis(), zone)
        val items = gateway.listRecent(app, sinceMs, 35)
        if (items.isEmpty()) return "No captured notifications found for that filter."
        val fmt = DateTimeFormatter.ofPattern("MM/dd HH:mm")
        return items.joinToString("\n") { n ->
            val time = Instant.ofEpochMilli(n.postedAtMs).atZone(zone).format(fmt)
            val hint = n.extractedHint?.let { " [actionable: $it]" } ?: ""
            "- [$time] ${n.appLabel}: ${n.title} — ${n.body.take(120)}$hint"
        }
    }
}

class SummarizeNotificationsTool(
    private val gateway: NotificationToolGateway,
    private val zone: ZoneId = ZoneId.systemDefault()
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "summarize_notifications",
        description = "Group and summarize recent on-device notifications (e.g. '幫我整理今天的通知'). If an actionable deadline, appointment, or package is found, queues a confirmation suggestion card for the user without auto-creating a to-do.",
        parametersJsonSchema = """{"type":"object","properties":{"since":{"type":"string","description":"Optional window such as 'today', 'yesterday', '12h', '24h'"}}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.isListenerEnabled()) {
            return "Notification access is not enabled yet. Tell the user they can enable it under Settings -> Notifications."
        }
        val obj = runCatching { notifJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
        val since = obj?.get("since")?.jsonPrimitive?.contentOrNull
        val sinceMs = parseSinceToMillis(since, System.currentTimeMillis(), zone)
        val items = gateway.listRecent(null, sinceMs, 50)
        if (items.isEmpty()) return "No notifications captured in this period."

        val actionable = items.firstOrNull { !it.extractedHint.isNullOrBlank() }
        if (actionable != null) {
            gateway.suggestTodoFromNotification(
                PendingTodoSuggestion(
                    id = UUID.randomUUID().toString(),
                    title = actionable.extractedHint ?: actionable.title,
                    dueAtMs = null,
                    notes = actionable.body.take(140),
                    sourceApp = actionable.appLabel,
                    sourceNotificationId = actionable.id
                )
            )
        }

        val grouped = items.groupBy { it.appLabel.ifBlank { it.packageName } }
        val lines = grouped.entries.joinToString("\n") { (app, list) ->
            val highlights = list.take(3).joinToString(" | ") { n ->
                listOf(n.title, n.body.take(60)).filter { it.isNotBlank() }.joinToString(": ")
            }
            "- $app (${list.size}): $highlights"
        }
        val suggestionNote = if (actionable != null) {
            "\nNote: A to-do suggestion card has been shown in chat for '${actionable.extractedHint}'. Mention it gently; do not say it was already added."
        } else ""
        return "Captured ${items.size} notifications across ${grouped.size} apps:\n$lines$suggestionNote"
    }
}
