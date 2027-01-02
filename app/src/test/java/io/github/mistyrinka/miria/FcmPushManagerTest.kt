package io.github.mistyrinka.miria

import io.github.mistyrinka.miria.core.model.ProactiveType
import io.github.mistyrinka.miria.proactive.FcmPushManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FcmPushManagerTest {

    @Test
    fun wakeupDataTriggersProactiveEngineCallback() {
        var triggeredCount = 0
        var receivedType: ProactiveType? = ProactiveType.QOTD

        val handled = FcmPushManager.handleWakeupData(
            data = mapOf("type" to "proactive_wakeup", "slot" to "wake_h00")
        ) { type ->
            triggeredCount++
            receivedType = type
        }
        assertTrue(handled)
        assertEquals(1, triggeredCount)
        assertNull(receivedType)

        val handledTyped = FcmPushManager.handleWakeupData(
            data = mapOf("type" to "proactive_wakeup", "proactive_type" to "EVENING_RECAP")
        ) { type ->
            triggeredCount++
            receivedType = type
        }
        assertTrue(handledTyped)
        assertEquals(2, triggeredCount)
        assertEquals(ProactiveType.EVENING_RECAP, receivedType)

        val ignored = FcmPushManager.handleWakeupData(
            data = mapOf("type" to "unknown_event")
        ) {
            triggeredCount++
        }
        assertFalse(ignored)
        assertEquals(2, triggeredCount)
    }
}
