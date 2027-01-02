package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.ProactiveSettings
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

class FcmWakeupTopicsTest {

    @Test
    fun computesUtcHourlyTopicsAcrossTimezones() {
        val settings = ProactiveSettings(
            enabled = true,
            fcmCloudWakeupEnabled = true,
            morningBriefEnabled = true,
            morningBriefWeekday = ProactiveTime(8, 0),
            morningBriefWeekend = ProactiveTime(9, 30),
            eveningRecapEnabled = true,
            eveningRecapWeekday = ProactiveTime(21, 30),
            eveningRecapWeekend = ProactiveTime(22, 0),
            qotdEnabled = false
        )
        // Asia/Hong_Kong is UTC+8:
        // 08:00 -> 00:00 UTC (wake_h00)
        // 09:30 -> 01:30 UTC (wake_h01)
        // 21:30 -> 13:30 UTC (wake_h13)
        // 22:00 -> 14:00 UTC (wake_h14)
        val hkTopics = FcmWakeupTopics.computeDesiredTopics(
            settings = settings,
            zoneId = ZoneId.of("Asia/Hong_Kong"),
            referenceDate = LocalDate.of(2027, 1, 4)
        )
        assertEquals(setOf("wake_h00", "wake_h01", "wake_h13", "wake_h14"), hkTopics)

        // America/New_York in winter (EST = UTC-5):
        // 08:00 -> 13:00 UTC (wake_h13), 09:30 -> 14:30 UTC (wake_h14)
        // 21:30 -> 02:30 UTC (wake_h02), 22:00 -> 03:00 UTC (wake_h03)
        val nyTopics = FcmWakeupTopics.computeDesiredTopics(
            settings = settings,
            zoneId = ZoneId.of("America/New_York"),
            referenceDate = LocalDate.of(2027, 1, 4)
        )
        assertEquals(setOf("wake_h13", "wake_h14", "wake_h02", "wake_h03"), nyTopics)
    }

    @Test
    fun disabledMasterOrFcmReturnsEmptyTopics() {
        val disabledFcm = ProactiveSettings(enabled = true, fcmCloudWakeupEnabled = false)
        assertTrue(FcmWakeupTopics.computeDesiredTopics(disabledFcm, ZoneId.of("UTC")).isEmpty())

        val disabledAll = ProactiveSettings(enabled = false, fcmCloudWakeupEnabled = true)
        assertTrue(FcmWakeupTopics.computeDesiredTopics(disabledAll, ZoneId.of("UTC")).isEmpty())
    }

    @Test
    fun computesTopicDiffCleanly() {
        val diff = FcmWakeupTopics.computeDiff(
            desired = setOf("wake_h00", "wake_h13"),
            currentlySubscribed = setOf("wake_h00", "wake_h08", "other_topic")
        )
        assertEquals(setOf("wake_h13"), diff.toSubscribe)
        assertEquals(setOf("wake_h08"), diff.toUnsubscribe)
    }

    @Test
    fun gmsAbsentOrUnconfiguredFallsBackToLocalScheduler() {
        val noGms = FcmWakeupTopics.resolveStatus(gmsAvailable = false, firebaseConfigured = true, userEnabled = true)
        assertEquals(FcmPushStatus.GMS_UNAVAILABLE, noGms)
        assertTrue(FcmWakeupTopics.shouldUseLocalFallback(noGms))

        val noConfig = FcmWakeupTopics.resolveStatus(gmsAvailable = true, firebaseConfigured = false, userEnabled = true)
        assertEquals(FcmPushStatus.NOT_CONFIGURED, noConfig)
        assertTrue(FcmWakeupTopics.shouldUseLocalFallback(noConfig))

        val disabled = FcmWakeupTopics.resolveStatus(gmsAvailable = true, firebaseConfigured = true, userEnabled = false)
        assertEquals(FcmPushStatus.DISABLED, disabled)
        assertTrue(FcmWakeupTopics.shouldUseLocalFallback(disabled))

        val ready = FcmWakeupTopics.resolveStatus(gmsAvailable = true, firebaseConfigured = true, userEnabled = true)
        assertEquals(FcmPushStatus.READY, ready)
        assertFalse(FcmWakeupTopics.shouldUseLocalFallback(ready))
    }

    @Test
    fun parsesValidWakeupPayloadsAndIgnoresUnknownMessages() {
        val generic = FcmWakeupTopics.parseWakeupPayload(
            mapOf("type" to "proactive_wakeup", "slot" to "wake_h00", "sent_at_utc" to "2027-01-02T00:00:00Z")
        )
        assertNotNull(generic)
        assertEquals("wake_h00", generic?.slotTopic)
        assertNull(generic?.proactiveType)

        val typed = FcmWakeupTopics.parseWakeupPayload(
            mapOf("type" to "proactive_wakeup", "proactive_type" to "MORNING_BRIEF")
        )
        assertEquals(ProactiveType.MORNING_BRIEF, typed?.proactiveType)

        assertNull(FcmWakeupTopics.parseWakeupPayload(mapOf("type" to "other")))
        assertNull(FcmWakeupTopics.parseWakeupPayload(emptyMap()))
    }

    @Test
    fun privacyPolicyBumpedToVersion2() {
        assertEquals(2, ConsentGate.CURRENT_PRIVACY_POLICY_VERSION)
        assertTrue(ConsentGate.needsPrivacyConsent(acceptedVersion = 1))
        assertFalse(ConsentGate.needsPrivacyConsent(acceptedVersion = 2))
    }
}
