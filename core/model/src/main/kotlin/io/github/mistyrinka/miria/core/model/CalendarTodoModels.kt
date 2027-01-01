package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
data class CalendarEvent(
    val id: String,
    val calendarId: Long = 0L,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val allDay: Boolean = false,
    val location: String = "",
    val description: String = "",
    val calendarName: String = ""
)

@Serializable
data class PendingCalendarEvent(
    val id: String,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val allDay: Boolean = false,
    val location: String = "",
    val notes: String = ""
)

@Serializable
data class TodoItem(
    val id: String,
    val title: String,
    val dueAtMs: Long? = null,
    val notes: String = "",
    val isDone: Boolean = false,
    val completedAtMs: Long? = null,
    val createdAtMs: Long = 0L,
    val sourceConversationId: String? = null,
    val explicitTime: Boolean = false,
    val reminderSent: Boolean = false
)
