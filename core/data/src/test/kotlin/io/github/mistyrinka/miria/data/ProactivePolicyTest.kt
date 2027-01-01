package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.ProactiveCandidate
import io.github.mistyrinka.miria.core.model.ProactiveLogEntry
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveStatus
import io.github.mistyrinka.miria.core.model.ProactiveTime
import io.github.mistyrinka.miria.core.model.ProactiveType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ProactivePolicyTest {

    private val zone = ZoneId.of("Asia/Taipei")

    private fun zdt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): ZonedDateTime =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)

    private fun cand(type: ProactiveType, key: String, nowMs: Long) = ProactiveCandidate(
        type = type,
        dedupeKey = key,
        facts = mapOf("note" to "test"),
        fallbackText = "fallback",
        scheduledAtMs = nowMs
    )

    private fun log(id: String, type: ProactiveType, key: String, sentAtMs: Long, status: ProactiveStatus = ProactiveStatus.SENT) =
        ProactiveLogEntry(
            id = id,
            type = type,
            dedupeKey = key,
            preview = "hi",
            scheduledAtMs = sentAtMs,
            sentAtMs = sentAtMs,
            status = status
        )

    @Test
    fun quietHoursRespectWeekdayAndWeekendSeparately() {
        val settings = ProactiveSettings(
            quietHoursWeekdayStart = ProactiveTime(23, 0),
            quietHoursWeekdayEnd = ProactiveTime(8, 0),
            quietHoursWeekendStart = ProactiveTime(23, 30),
            quietHoursWeekendEnd = ProactiveTime(9, 30)
        )
        assertTrue(ProactivePolicy.isInQuietHours(zdt(2027, 1, 4, 23, 5), settings))
        assertTrue(ProactivePolicy.isInQuietHours(zdt(2027, 1, 4, 7, 59), settings))
        assertFalse(ProactivePolicy.isInQuietHours(zdt(2027, 1, 4, 8, 0), settings))
        assertFalse(ProactivePolicy.isInQuietHours(zdt(2027, 1, 4, 22, 59), settings))

        assertFalse(ProactivePolicy.isInQuietHours(zdt(2027, 1, 2, 23, 15), settings))
        assertTrue(ProactivePolicy.isInQuietHours(zdt(2027, 1, 2, 23, 30), settings))
        assertTrue(ProactivePolicy.isInQuietHours(zdt(2027, 1, 2, 9, 15), settings))
        assertFalse(ProactivePolicy.isInQuietHours(zdt(2027, 1, 2, 9, 30), settings))
    }

    @Test
    fun sameDayQuietHoursRangeWorks() {
        val settings = ProactiveSettings(
            quietHoursWeekdayStart = ProactiveTime(13, 0),
            quietHoursWeekdayEnd = ProactiveTime(14, 0)
        )
        assertTrue(ProactivePolicy.isInQuietHours(zdt(2027, 1, 4, 13, 30), settings))
        assertFalse(ProactivePolicy.isInQuietHours(zdt(2027, 1, 4, 14, 0), settings))
        assertFalse(ProactivePolicy.isInQuietHours(zdt(2027, 1, 4, 12, 59), settings))
    }

    @Test
    fun pauseUntilDateBlocksEvaluation() {
        val now = zdt(2027, 1, 4, 10, 0)
        val nowMs = now.toInstant().toEpochMilli()
        val settings = ProactiveSettings(pausedUntilEpochDay = now.toLocalDate().toEpochDay())
        assertTrue(ProactivePolicy.isPaused(now.toLocalDate(), settings))
        assertFalse(ProactivePolicy.isPaused(now.toLocalDate().plusDays(1), settings))

        val candidate = cand(ProactiveType.MORNING_BRIEF, "brief:2027-01-04", nowMs)
        val decision = ProactivePolicy.evaluate(listOf(candidate), settings, now, emptyList())
        assertNull(decision.selected)
    }

    @Test
    fun dailyCapAndMinGapEnforced() {
        val now = zdt(2027, 1, 4, 14, 0)
        val nowMs = now.toInstant().toEpochMilli()
        val settings = ProactiveSettings(maxPerDay = 2, minGapMinutes = 60)
        val candidate = cand(ProactiveType.WEATHER, "weather:rain", nowMs)

        val recent30m = listOf(log("1", ProactiveType.MORNING_BRIEF, "brief:1", nowMs - 30 * 60_000L))
        assertNull(ProactivePolicy.evaluate(listOf(candidate), settings, now, recent30m).selected)

        val twoToday = listOf(
            log("1", ProactiveType.MORNING_BRIEF, "brief:1", nowMs - 4 * 3_600_000L, ProactiveStatus.OPENED),
            log("2", ProactiveType.MEMORY_FOLLOWUP, "mem:1", nowMs - 2 * 3_600_000L, ProactiveStatus.OPENED)
        )
        assertNull(ProactivePolicy.evaluate(listOf(candidate), settings, now, twoToday).selected)

        val oneEarlier = listOf(log("1", ProactiveType.MORNING_BRIEF, "brief:1", nowMs - 90 * 60_000L, ProactiveStatus.OPENED))
        assertEquals(candidate, ProactivePolicy.evaluate(listOf(candidate), settings, now, oneEarlier).selected)
    }

    @Test
    fun priorityOrderAndDedupeWork() {
        val now = zdt(2027, 1, 4, 10, 0)
        val nowMs = now.toInstant().toEpochMilli()
        val settings = ProactiveSettings(eveningRecapEnabled = true, qotdEnabled = true)
        val morning = cand(ProactiveType.MORNING_BRIEF, "brief:1", nowMs)
        val weather = cand(ProactiveType.WEATHER, "weather:1", nowMs)
        val followup = cand(ProactiveType.MEMORY_FOLLOWUP, "mem:1", nowMs)

        val d1 = ProactivePolicy.evaluate(listOf(morning, weather, followup), settings, now, emptyList())
        assertEquals(followup, d1.selected)

        val logs = listOf(log("1", ProactiveType.MEMORY_FOLLOWUP, "mem:1", nowMs - 3 * 3_600_000L, ProactiveStatus.OPENED))
        val d2 = ProactivePolicy.evaluate(listOf(morning, weather, followup), settings, now, logs)
        assertEquals(weather, d2.selected)
    }

    @Test
    fun autoThrottleTriggersAfterTwoConsecutiveIgnores() {
        val now = zdt(2027, 1, 4, 10, 0)
        val nowMs = now.toInstant().toEpochMilli()
        val settings = ProactiveSettings(
            ignoredStreaks = mapOf(ProactiveType.MORNING_BRIEF to 2),
            throttledTypes = setOf(ProactiveType.MORNING_BRIEF)
        )
        val candidate = cand(ProactiveType.MORNING_BRIEF, "brief:2027-01-04", nowMs)

        val recentLog = listOf(log("1", ProactiveType.MORNING_BRIEF, "brief:2027-01-03", nowMs - 24 * 3_600_000L, ProactiveStatus.DISMISSED))
        assertNull(ProactivePolicy.evaluate(listOf(candidate), settings, now, recentLog).selected)

        val oldLog = listOf(log("1", ProactiveType.MORNING_BRIEF, "brief:2026-12-31", nowMs - 4 * 24 * 3_600_000L, ProactiveStatus.DISMISSED))
        assertEquals(candidate, ProactivePolicy.evaluate(listOf(candidate), settings, now, oldLog).selected)
    }

    @Test
    fun inactivityCheckinSuppressedAfterIgnoresUntilInteraction() {
        val now = zdt(2027, 1, 10, 11, 0)
        val nowMs = now.toInstant().toEpochMilli()
        val candidate = cand(ProactiveType.INACTIVITY_CHECKIN, "checkin:1", nowMs)
        val suppressed = ProactiveSettings(
            inactivityCheckinEnabled = true,
            checkinSuppressedUntilInteraction = true
        )
        assertNull(ProactivePolicy.evaluate(listOf(candidate), suppressed, now, emptyList()).selected)

        val active = ProactivePolicy.applyEngagedFeedback(suppressed, null)
        assertEquals(candidate, ProactivePolicy.evaluate(listOf(candidate), active, now, emptyList()).selected)
    }

    @Test
    fun nextScheduledOccurrenceRespectsWeekdayAndWeekendTimes() {
        val now = zdt(2027, 1, 1, 10, 0)
        val settings = ProactiveSettings()
        val next = ProactivePolicy.nextScheduledOccurrence(ProactiveType.MORNING_BRIEF, now, settings)
        assertNotNull(next)
        assertEquals(LocalDate.of(2027, 1, 2), next!!.toLocalDate())
        assertEquals(9, next.hour)
        assertEquals(30, next.minute)
    }

    @Test
    fun memoryDateParserFindsBirthdaysAndEventsAcrossLocales() {
        val today = LocalDate.of(2027, 1, 2)
        val memories = listOf(
            MemoryEntry(id = "b1", content = "妹妹的生日是 1月3日", kind = MemoryKind.CORE_FACT),
            MemoryEntry(id = "e1", content = "2027-01-04 牙醫回診", kind = MemoryKind.EVENT),
            MemoryEntry(id = "e2", content = "Project demo on Jan 2", kind = MemoryKind.EVENT),
            MemoryEntry(id = "e3", content = "1월 1일 새해 모임", kind = MemoryKind.EVENT),
            MemoryEntry(id = "other", content = "Likes oolong tea", kind = MemoryKind.CORE_FACT)
        )
        val matched = MemoryDateParser.findMatches(memories, today)
        val byId = matched.associateBy { it.memory.id }

        assertEquals(MemoryMatchKind.BIRTHDAY_EVE, byId["b1"]?.matchKind)
        assertEquals(MemoryMatchKind.EVENT_UPCOMING, byId["e1"]?.matchKind)
        assertEquals(MemoryMatchKind.EVENT_DAY_OF, byId["e2"]?.matchKind)
        assertEquals(MemoryMatchKind.EVENT_FOLLOWUP, byId["e3"]?.matchKind)
        assertNull(byId["other"])
    }

    @Test
    fun userReminderBypassesDailyCapAndRespectsQuietHoursUnlessExplicitTime() {
        // 14:00 with 3 pushes already today (cap = 3) -> normal push blocked, USER_REMINDER allowed
        val afternoon = zdt(2027, 1, 4, 14, 0)
        val afternoonMs = afternoon.toInstant().toEpochMilli()
        val settings = ProactiveSettings(maxPerDay = 3, minGapMinutes = 60)
        val logs = listOf(
            log("1", ProactiveType.MORNING_BRIEF, "b:1", afternoonMs - 5 * 3_600_000L),
            log("2", ProactiveType.WEATHER, "w:1", afternoonMs - 3 * 3_600_000L),
            log("3", ProactiveType.MEMORY_FOLLOWUP, "m:1", afternoonMs - 10 * 60_000L)
        )
        val reminder = ProactiveCandidate(
            type = ProactiveType.USER_REMINDER,
            dedupeKey = "todo_reminder:r1",
            facts = mapOf("title" to "交房租"),
            fallbackText = "提醒你：交房租。",
            scheduledAtMs = afternoonMs,
            bypassDailyCap = true,
            bypassQuietHours = false
        )
        assertEquals(reminder, ProactivePolicy.evaluate(listOf(reminder), settings, afternoon, logs).selected)

        // During quiet hours (23:30): without explicitTime -> blocked; with explicitTime -> allowed
        val quietNow = zdt(2027, 1, 4, 23, 30)
        val quietMs = quietNow.toInstant().toEpochMilli()
        val noExplicit = reminder.copy(dedupeKey = "todo_reminder:r2", scheduledAtMs = quietMs, bypassQuietHours = false)
        val withExplicit = reminder.copy(dedupeKey = "todo_reminder:r3", scheduledAtMs = quietMs, bypassQuietHours = true)
        assertNull(ProactivePolicy.evaluate(listOf(noExplicit), settings, quietNow, emptyList()).selected)
        assertEquals(withExplicit, ProactivePolicy.evaluate(listOf(withExplicit), settings, quietNow, emptyList()).selected)
    }

    @Test
    fun calendarEventReminderDisabledByDefaultAndRespectsToggle() {
        val now = zdt(2027, 1, 4, 10, 0)
        val nowMs = now.toInstant().toEpochMilli()
        val calCand = cand(ProactiveType.CALENDAR_EVENT, "cal:1", nowMs)
        assertNull(ProactivePolicy.evaluate(listOf(calCand), ProactiveSettings(), now, emptyList()).selected)
        assertEquals(calCand, ProactivePolicy.evaluate(listOf(calCand), ProactiveSettings(calendarReminderEnabled = true), now, emptyList()).selected)
    }

    @Test
    fun notificationDigestDisabledByDefaultAndRespectsCapAndQuietHours() {
        val now = zdt(2027, 1, 4, 14, 0)
        val nowMs = now.toInstant().toEpochMilli()
        val digest = cand(ProactiveType.NOTIFICATION_DIGEST, "notif_digest:2027-01-04:pm", nowMs)
        // Default OFF
        assertNull(ProactivePolicy.evaluate(listOf(digest), ProactiveSettings(), now, emptyList()).selected)
        // Enabled -> allowed outside quiet hours
        val enabled = ProactiveSettings(notificationDigestEnabled = true)
        assertEquals(digest, ProactivePolicy.evaluate(listOf(digest), enabled, now, emptyList()).selected)
        // Respects quiet hours
        val quiet = zdt(2027, 1, 4, 23, 30)
        assertNull(ProactivePolicy.evaluate(listOf(digest), enabled, quiet, emptyList()).selected)
    }
}
