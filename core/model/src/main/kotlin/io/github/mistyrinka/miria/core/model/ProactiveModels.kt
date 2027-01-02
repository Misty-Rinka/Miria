package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProactiveType(val priority: Int, val channelId: String) {
    USER_REMINDER(priority = 90, channelId = "miria_proactive_followup"),
    CALENDAR_EVENT(priority = 60, channelId = "miria_proactive_followup"),
    MEMORY_FOLLOWUP(priority = 50, channelId = "miria_proactive_followup"),
    BIRTHDAY_ANNIVERSARY(priority = 48, channelId = "miria_proactive_followup"),
    WEATHER(priority = 40, channelId = "miria_weather"),
    MORNING_BRIEF(priority = 30, channelId = "miria_proactive_brief"),
    NOTIFICATION_DIGEST(priority = 28, channelId = "miria_proactive_brief"),
    EVENING_RECAP(priority = 25, channelId = "miria_proactive_brief"),
    QOTD(priority = 20, channelId = "miria_proactive_brief"),
    INACTIVITY_CHECKIN(priority = 10, channelId = "miria_proactive_checkin")
}

@Serializable
enum class ProactiveStatus {
    SENT,
    OPENED,
    REPLIED,
    DISMISSED,
    SNOOZED,
    THROTTLED,
    SKIPPED
}

@Serializable
data class ProactiveTime(
    val hour: Int,
    val minute: Int
) {
    val clampedHour: Int get() = hour.coerceIn(0, 23)
    val clampedMinute: Int get() = minute.coerceIn(0, 59)
    fun toMinutes(): Int = clampedHour * 60 + clampedMinute
    fun formatHHmm(): String = String.format("%02d:%02d", clampedHour, clampedMinute)
}

@Serializable
data class ProactiveSettings(
    val enabled: Boolean = true,
    val morningBriefEnabled: Boolean = true,
    val morningBriefWeekday: ProactiveTime = ProactiveTime(8, 0),
    val morningBriefWeekend: ProactiveTime = ProactiveTime(9, 30),
    val weatherEnabled: Boolean = true,
    val memoryFollowupEnabled: Boolean = true,
    val birthdayEnabled: Boolean = true,
    val calendarReminderEnabled: Boolean = false,
    val calendarLeadMinutes: Int = 30,
    val exactRemindersEnabled: Boolean = false,
    val notificationDigestEnabled: Boolean = false,
    val qotdEnabled: Boolean = false,
    val qotdWeekday: ProactiveTime = ProactiveTime(19, 0),
    val qotdWeekend: ProactiveTime = ProactiveTime(19, 0),
    val eveningRecapEnabled: Boolean = false,
    val eveningRecapWeekday: ProactiveTime = ProactiveTime(21, 30),
    val eveningRecapWeekend: ProactiveTime = ProactiveTime(22, 0),
    val inactivityCheckinEnabled: Boolean = false,
    val inactivityDaysThreshold: Int = 3,
    val quietHoursWeekdayStart: ProactiveTime = ProactiveTime(23, 0),
    val quietHoursWeekdayEnd: ProactiveTime = ProactiveTime(8, 0),
    val quietHoursWeekendStart: ProactiveTime = ProactiveTime(23, 30),
    val quietHoursWeekendEnd: ProactiveTime = ProactiveTime(9, 30),
    val maxPerDay: Int = 3,
    val minGapMinutes: Int = 60,
    val useLlmGeneration: Boolean = true,
    val dailyTokenBudget: Int = 4500,
    val showContentOnLockScreen: Boolean = false,
    val pausedUntilEpochDay: Long? = null,
    val throttledTypes: Set<ProactiveType> = emptySet(),
    val ignoredStreaks: Map<ProactiveType, Int> = emptyMap(),
    val checkinSuppressedUntilInteraction: Boolean = false,
    val fcmCloudWakeupEnabled: Boolean = true
) {
    fun isTypeEnabled(type: ProactiveType): Boolean = when (type) {
        ProactiveType.USER_REMINDER -> true
        ProactiveType.CALENDAR_EVENT -> calendarReminderEnabled
        ProactiveType.MORNING_BRIEF -> morningBriefEnabled
        ProactiveType.NOTIFICATION_DIGEST -> notificationDigestEnabled
        ProactiveType.WEATHER -> weatherEnabled
        ProactiveType.QOTD -> qotdEnabled
        ProactiveType.MEMORY_FOLLOWUP -> memoryFollowupEnabled
        ProactiveType.BIRTHDAY_ANNIVERSARY -> birthdayEnabled
        ProactiveType.EVENING_RECAP -> eveningRecapEnabled
        ProactiveType.INACTIVITY_CHECKIN -> inactivityCheckinEnabled && !checkinSuppressedUntilInteraction
    }
}

@Serializable
data class ProactiveLogEntry(
    val id: String,
    val type: ProactiveType,
    val dedupeKey: String,
    val preview: String,
    val scheduledAtMs: Long,
    val sentAtMs: Long,
    val messageId: String? = null,
    val conversationId: String? = null,
    val generatedByLlm: Boolean = false,
    val status: ProactiveStatus = ProactiveStatus.SENT,
    val skipReason: String? = null
)

data class ProactiveCandidate(
    val type: ProactiveType,
    val dedupeKey: String,
    val facts: Map<String, String>,
    val fallbackText: String,
    val scheduledAtMs: Long,
    val validUntilMs: Long? = null,
    val priority: Int = type.priority,
    val bypassDailyCap: Boolean = type == ProactiveType.USER_REMINDER,
    val bypassQuietHours: Boolean = false
)
