package io.github.mistyrinka.miria.proactive

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import io.github.mistyrinka.miria.data.ProactivePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives data-only, high-priority FCM wake-up pings from the free GitHub Actions
 * hourly cron and delegates to the on-device ProactiveEngine (same caps & quiet hours;
 * no chat content or API keys ever leave the device).
 */
class MiriaFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data.isEmpty()) return
        FcmPushManager.handleWakeupData(message.data) { requestedType ->
            ProactiveScheduler.enqueueOneTimeEvaluation(applicationContext, requestedType)
        }
    }

    override fun onNewToken(token: String) {
        serviceScope.launch {
            runCatching {
                val settings = ProactivePreferences(applicationContext).currentSettings()
                FcmPushManager.syncTopics(applicationContext, settings)
            }
        }
    }
}
