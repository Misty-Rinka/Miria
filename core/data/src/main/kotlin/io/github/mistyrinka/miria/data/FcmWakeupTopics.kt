package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveTime
import io.github.mistyrinka.miria.core.model.ProactiveType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

enum class FcmPushStatus {
    READY,
    GMS_UNAVAILABLE,
    NOT_CONFIGURED,
    DISABLED
}

data class FcmTopicDiff(
    val toSubscribe: Set<String>,
    val toUnsubscribe: Set<String>
)

data class FcmWakeupPayload(
    val slotTopic: String?,
    val proactiveType: ProactiveType?,
    val sentAtUtc: String?
)

/**
 * Pure JVM logic for FCM Cloud Wake-Up topic computation, diffing, payload parsing,
 * and GMS-absent fallback scheduling decisions.
 *
 * Uses 24 hourly UTC topics (wake_h00 .. wake_h23) so a free hourly GitHub Actions
 * cron can wake devices on schedule without storing any per-user tokens or schedules
 * on any server.
 */
object FcmWakeupTopics {
    const val TOPIC_PREFIX = "wake_h"
    const val MESSAGE_TYPE_WAKEUP = "proactive_wakeup"

    val ALL_HOURLY_TOPICS: Set<String> = (0..23).map { formatUtcHourTopic(it) }.toSet()

    fun formatUtcHourTopic(utcHour: Int): String {
        val normalized = ((utcHour % 24) + 24) % 24
        return String.format("%s%02d", TOPIC_PREFIX, normalized)
    }

    /**
     * Computes the set of UTC hourly topics the device should subscribe to given
     * the user's local proactive schedule and timezone.
     */
    fun computeDesiredTopics(
        settings: ProactiveSettings,
        zoneId: ZoneId = ZoneId.systemDefault(),
        referenceDate: LocalDate = LocalDate.now(zoneId)
    ): Set<String> {
        if (!settings.enabled || !settings.fcmCloudWakeupEnabled) return emptySet()

        val weekdayDate = referenceDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
        val weekendDate = referenceDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))

        val topics = linkedSetOf<String>()
        fun addSlot(date: LocalDate, time: ProactiveTime) {
            val localZdt = ZonedDateTime.of(
                date,
                LocalTime.of(time.clampedHour, time.clampedMinute),
                zoneId
            )
            val utcHour = localZdt.withZoneSameInstant(ZoneOffset.UTC).hour
            topics += formatUtcHourTopic(utcHour)
        }

        if (settings.morningBriefEnabled) {
            addSlot(weekdayDate, settings.morningBriefWeekday)
            addSlot(weekendDate, settings.morningBriefWeekend)
        }
        if (settings.qotdEnabled) {
            addSlot(weekdayDate, settings.qotdWeekday)
            addSlot(weekendDate, settings.qotdWeekend)
        }
        if (settings.eveningRecapEnabled) {
            addSlot(weekdayDate, settings.eveningRecapWeekday)
            addSlot(weekendDate, settings.eveningRecapWeekend)
        }
        return topics
    }

    fun computeDiff(
        desired: Set<String>,
        currentlySubscribed: Set<String>
    ): FcmTopicDiff {
        val managedCurrent = currentlySubscribed.filter { it.startsWith(TOPIC_PREFIX) }.toSet()
        return FcmTopicDiff(
            toSubscribe = desired - managedCurrent,
            toUnsubscribe = managedCurrent - desired
        )
    }

    fun resolveStatus(
        gmsAvailable: Boolean,
        firebaseConfigured: Boolean,
        userEnabled: Boolean
    ): FcmPushStatus = when {
        !gmsAvailable -> FcmPushStatus.GMS_UNAVAILABLE
        !firebaseConfigured -> FcmPushStatus.NOT_CONFIGURED
        !userEnabled -> FcmPushStatus.DISABLED
        else -> FcmPushStatus.READY
    }

    fun shouldUseLocalFallback(status: FcmPushStatus): Boolean = status != FcmPushStatus.READY

    fun parseWakeupPayload(data: Map<String, String>): FcmWakeupPayload? {
        if (data["type"] != MESSAGE_TYPE_WAKEUP) return null
        val slot = data["slot"]?.takeIf { it.isNotBlank() }
        val rawType = data["proactive_type"]?.takeIf { it.isNotBlank() }
        val parsedType = rawType?.let { runCatching { ProactiveType.valueOf(it) }.getOrNull() }
        return FcmWakeupPayload(
            slotTopic = slot,
            proactiveType = parsedType,
            sentAtUtc = data["sent_at_utc"]?.takeIf { it.isNotBlank() }
        )
    }
}
