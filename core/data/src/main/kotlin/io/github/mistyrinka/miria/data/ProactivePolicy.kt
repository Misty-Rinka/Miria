package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.ProactiveCandidate
import io.github.mistyrinka.miria.core.model.ProactiveLogEntry
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveStatus
import io.github.mistyrinka.miria.core.model.ProactiveTime
import io.github.mistyrinka.miria.core.model.ProactiveType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

data class ProactiveDecision(
    val selected: ProactiveCandidate?,
    val skipped: List<Pair<ProactiveCandidate, String>> = emptyList()
)

object ProactivePolicy {
    const val AUTO_THROTTLE_STREAK = 2
    const val THROTTLE_COOLDOWN_DAYS = 3L
    const val CHECKIN_MIN_GAP_DAYS = 7L

    fun isWeekend(date: LocalDate): Boolean =
        date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

    fun isPaused(date: LocalDate, settings: ProactiveSettings): Boolean {
        val until = settings.pausedUntilEpochDay ?: return false
        return date.toEpochDay() <= until
    }

    fun quietHoursFor(date: LocalDate, settings: ProactiveSettings): Pair<ProactiveTime, ProactiveTime> =
        if (isWeekend(date)) settings.quietHoursWeekendStart to settings.quietHoursWeekendEnd
        else settings.quietHoursWeekdayStart to settings.quietHoursWeekdayEnd

    fun isInQuietHours(now: ZonedDateTime, settings: ProactiveSettings): Boolean {
        val (start, end) = quietHoursFor(now.toLocalDate(), settings)
        val currentMin = now.hour * 60 + now.minute
        val startMin = start.toMinutes()
        val endMin = end.toMinutes()
        if (startMin == endMin) return false
        return if (startMin > endMin) {
            // Overnight range, e.g. 23:00 - 08:00
            currentMin >= startMin || currentMin < endMin
        } else {
            // Same-day range, e.g. 13:00 - 14:00
            currentMin in startMin until endMin
        }
    }

    fun scheduledTimeFor(type: ProactiveType, date: LocalDate, settings: ProactiveSettings): ProactiveTime? {
        val weekend = isWeekend(date)
        return when (type) {
            ProactiveType.MORNING_BRIEF -> if (weekend) settings.morningBriefWeekend else settings.morningBriefWeekday
            ProactiveType.QOTD -> if (weekend) settings.qotdWeekend else settings.qotdWeekday
            ProactiveType.EVENING_RECAP -> if (weekend) settings.eveningRecapWeekend else settings.eveningRecapWeekday
            else -> null
        }
    }

    fun nextScheduledOccurrence(
        type: ProactiveType,
        now: ZonedDateTime,
        settings: ProactiveSettings
    ): ZonedDateTime? {
        if (!settings.enabled || !settings.isTypeEnabled(type)) return null
        for (dayOffset in 0L..14L) {
            val date = now.toLocalDate().plusDays(dayOffset)
            if (isPaused(date, settings)) continue
            val time = scheduledTimeFor(type, date, settings) ?: return null
            val candidate = ZonedDateTime.of(
                date,
                LocalTime.of(time.clampedHour, time.clampedMinute),
                now.zone
            )
            if (candidate.isAfter(now)) return candidate
        }
        return null
    }

    fun isSentStatus(status: ProactiveStatus): Boolean =
        status == ProactiveStatus.SENT ||
            status == ProactiveStatus.OPENED ||
            status == ProactiveStatus.REPLIED ||
            status == ProactiveStatus.DISMISSED ||
            status == ProactiveStatus.SNOOZED ||
            status == ProactiveStatus.THROTTLED

    fun applyIgnoredFeedback(settings: ProactiveSettings, type: ProactiveType): ProactiveSettings {
        val nextStreak = (settings.ignoredStreaks[type] ?: 0) + 1
        val nextStreaks = settings.ignoredStreaks + (type to nextStreak)
        return if (nextStreak >= AUTO_THROTTLE_STREAK) {
            if (type == ProactiveType.INACTIVITY_CHECKIN) {
                settings.copy(
                    ignoredStreaks = nextStreaks,
                    throttledTypes = settings.throttledTypes + type,
                    checkinSuppressedUntilInteraction = true
                )
            } else {
                settings.copy(
                    ignoredStreaks = nextStreaks,
                    throttledTypes = settings.throttledTypes + type
                )
            }
        } else {
            settings.copy(ignoredStreaks = nextStreaks)
        }
    }

    fun applyEngagedFeedback(settings: ProactiveSettings, type: ProactiveType?): ProactiveSettings {
        val updatedStreaks = if (type != null) settings.ignoredStreaks - type else emptyMap()
        return settings.copy(
            ignoredStreaks = updatedStreaks,
            checkinSuppressedUntilInteraction = false
        )
    }

    fun evaluate(
        candidates: List<ProactiveCandidate>,
        settings: ProactiveSettings,
        now: ZonedDateTime,
        recentLog: List<ProactiveLogEntry>
    ): ProactiveDecision {
        if (candidates.isEmpty()) return ProactiveDecision(null)
        val skipped = mutableListOf<Pair<ProactiveCandidate, String>>()
        val nowMs = now.toInstant().toEpochMilli()
        val today = now.toLocalDate()

        if (!settings.enabled) {
            return ProactiveDecision(null, candidates.map { it to "master_off" })
        }

        val paused = isPaused(today, settings)
        val inQuiet = isInQuietHours(now, settings)

        val startOfDayMs = today.atStartOfDay(now.zone).toInstant().toEpochMilli()
        val sentLogs = recentLog.filter { isSentStatus(it.status) }
        val sentTodayNonReminder = sentLogs.filter { it.sentAtMs >= startOfDayMs && it.type != ProactiveType.USER_REMINDER }
        val cap = settings.maxPerDay.coerceIn(1, 5)
        val capReached = sentTodayNonReminder.size >= cap

        val lastSentMs = sentLogs.maxOfOrNull { it.sentAtMs }
        val minGapMs = TimeUnit.MINUTES.toMillis(settings.minGapMinutes.coerceAtLeast(0).toLong())
        val gapBlocked = lastSentMs != null && nowMs - lastSentMs < minGapMs

        val existingKeys = sentLogs.map { it.dedupeKey }.toSet()
        val eligible = mutableListOf<ProactiveCandidate>()

        for (candidate in candidates) {
            val isUserReminder = candidate.type == ProactiveType.USER_REMINDER || candidate.bypassDailyCap
            if (paused && !isUserReminder) {
                skipped += candidate to "paused"
                continue
            }
            if (inQuiet && !candidate.bypassQuietHours) {
                skipped += candidate to "quiet_hours"
                continue
            }
            if (capReached && !candidate.bypassDailyCap) {
                skipped += candidate to "daily_cap"
                continue
            }
            if (gapBlocked && !candidate.bypassDailyCap) {
                skipped += candidate to "min_gap"
                continue
            }
            if (!settings.isTypeEnabled(candidate.type)) {
                skipped += candidate to "type_disabled"
                continue
            }
            val validUntil = candidate.validUntilMs
            if (validUntil != null && nowMs > validUntil) {
                skipped += candidate to "expired"
                continue
            }
            if (candidate.dedupeKey in existingKeys) {
                skipped += candidate to "dedupe"
                continue
            }
            val lastOfTypeMs = sentLogs.filter { it.type == candidate.type }.maxOfOrNull { it.sentAtMs }
            if (candidate.type == ProactiveType.INACTIVITY_CHECKIN && lastOfTypeMs != null) {
                if (nowMs - lastOfTypeMs < TimeUnit.DAYS.toMillis(CHECKIN_MIN_GAP_DAYS)) {
                    skipped += candidate to "checkin_cooldown"
                    continue
                }
            }
            if (candidate.type in settings.throttledTypes && lastOfTypeMs != null && !isUserReminder) {
                if (nowMs - lastOfTypeMs < TimeUnit.DAYS.toMillis(THROTTLE_COOLDOWN_DAYS)) {
                    skipped += candidate to "throttled"
                    continue
                }
            }
            eligible += candidate
        }

        if (eligible.isEmpty()) return ProactiveDecision(null, skipped)

        val sorted = eligible.sortedWith(
            compareByDescending<ProactiveCandidate> { it.priority }
                .thenBy { it.scheduledAtMs }
        )
        val chosen = sorted.first()
        sorted.drop(1).forEach { skipped += it to "deferred_lower_priority" }
        return ProactiveDecision(chosen, skipped)
    }
}
