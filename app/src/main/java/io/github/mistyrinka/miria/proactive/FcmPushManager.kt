package io.github.mistyrinka.miria.proactive

import android.content.Context
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveType
import io.github.mistyrinka.miria.data.FcmPushStatus
import io.github.mistyrinka.miria.data.FcmWakeupTopics
import java.time.ZoneId

/**
 * Manages optional FCM Cloud Wake-Up topic subscriptions with graceful fallback
 * when Google Play Services (GMS) is absent or google-services.json is not bundled.
 */
object FcmPushManager {
    private const val TAG = "MiriaFcm"
    private const val PREFS_NAME = "miria_fcm_topics"
    private const val KEY_SUBSCRIBED = "subscribed_topics"

    fun isGmsAvailable(context: Context): Boolean = runCatching {
        GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context.applicationContext) == ConnectionResult.SUCCESS
    }.getOrDefault(false)

    fun isFirebaseConfigured(context: Context): Boolean = runCatching {
        val appCtx = context.applicationContext
        FirebaseApp.getApps(appCtx).isNotEmpty() || FirebaseApp.initializeApp(appCtx) != null
    }.getOrDefault(false)

    fun currentStatus(context: Context, settings: ProactiveSettings): FcmPushStatus {
        return FcmWakeupTopics.resolveStatus(
            gmsAvailable = isGmsAvailable(context),
            firebaseConfigured = isFirebaseConfigured(context),
            userEnabled = settings.enabled && settings.fcmCloudWakeupEnabled
        )
    }

    fun desiredTopicsForDisplay(
        settings: ProactiveSettings,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<String> = FcmWakeupTopics.computeDesiredTopics(settings, zoneId).sorted()

    /**
     * Synchronizes FCM topic subscriptions for the user's proactive schedule.
     * Safe to call on devices without GMS or builds without google-services.json:
     * returns the current status and lets local WorkManager/AlarmManager handle scheduling.
     */
    fun syncTopics(
        context: Context,
        settings: ProactiveSettings,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FcmPushStatus {
        val appCtx = context.applicationContext
        val gmsOk = isGmsAvailable(appCtx)
        val fbOk = if (gmsOk) isFirebaseConfigured(appCtx) else false
        val status = FcmWakeupTopics.resolveStatus(
            gmsAvailable = gmsOk,
            firebaseConfigured = fbOk,
            userEnabled = settings.enabled && settings.fcmCloudWakeupEnabled
        )
        if (!gmsOk || !fbOk) {
            return status
        }

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_SUBSCRIBED, emptySet()).orEmpty()
        val desired = FcmWakeupTopics.computeDesiredTopics(settings, zoneId)
        val diff = FcmWakeupTopics.computeDiff(desired, current)

        if (diff.toSubscribe.isEmpty() && diff.toUnsubscribe.isEmpty()) {
            return status
        }

        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            diff.toSubscribe.forEach { topic ->
                messaging.subscribeToTopic(topic)
                    .addOnFailureListener { e -> Log.w(TAG, "Failed to subscribe $topic", e) }
            }
            diff.toUnsubscribe.forEach { topic ->
                messaging.unsubscribeFromTopic(topic)
                    .addOnFailureListener { e -> Log.w(TAG, "Failed to unsubscribe $topic", e) }
            }
            prefs.edit().putStringSet(KEY_SUBSCRIBED, desired).apply()
        }.onFailure { e ->
            Log.w(TAG, "FCM topic sync skipped; local scheduler remains active", e)
        }
        return status
    }

    /**
     * Handles an incoming data-only FCM message and enqueues local proactive evaluation.
     * Returns true if the message was a valid wake-up trigger.
     */
    fun handleWakeupData(
        data: Map<String, String>,
        onTriggerEvaluation: (ProactiveType?) -> Unit
    ): Boolean {
        val payload = FcmWakeupTopics.parseWakeupPayload(data) ?: return false
        onTriggerEvaluation(payload.proactiveType)
        return true
    }
}
