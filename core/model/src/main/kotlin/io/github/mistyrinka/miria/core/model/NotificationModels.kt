package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class NotificationCategory {
    MESSAGING,
    EMAIL,
    DELIVERY,
    OTHER
}

@Serializable
data class CapturedNotification(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val postedAtMs: Long,
    val category: NotificationCategory = NotificationCategory.OTHER,
    val extractedHint: String? = null
)

@Serializable
data class NotificationSettings(
    val allowedPackages: Set<String> = emptySet(),
    val retentionDays: Int = 3
)

@Serializable
data class PendingTodoSuggestion(
    val id: String,
    val title: String,
    val dueAtMs: Long? = null,
    val notes: String = "",
    val sourceApp: String = "",
    val sourceNotificationId: String = ""
)
