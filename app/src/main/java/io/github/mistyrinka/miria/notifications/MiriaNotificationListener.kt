package io.github.mistyrinka.miria.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.mistyrinka.miria.core.model.CapturedNotification
import io.github.mistyrinka.miria.data.MiriaDatabase
import io.github.mistyrinka.miria.data.NotificationPreferences
import io.github.mistyrinka.miria.data.NotificationRedactor
import io.github.mistyrinka.miria.data.NotificationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.TimeUnit

class MiriaNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        val pkg = posted.packageName ?: return
        if (pkg == packageName) return
        val notif = posted.notification ?: return

        // Ignore ongoing, foreground service, media transport, call, and progress notifications
        val flags = notif.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        val cat = notif.category
        if (cat == Notification.CATEGORY_TRANSPORT || cat == Notification.CATEGORY_CALL || cat == Notification.CATEGORY_PROGRESS) return
        val extras = notif.extras ?: return
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return

        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawBody = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (rawTitle.isBlank() && rawBody.isBlank()) return

        // Never store OTP / verification codes or banking auth notifications
        if (NotificationRedactor.isOtpOrVerification(rawTitle, rawBody, pkg)) return

        scope.launch {
            val prefs = NotificationPreferences(applicationContext)
            val settings = prefs.currentSettings()
            if (pkg !in settings.allowedPackages) return@launch

            val appLabel = runCatching {
                val ai = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)

            val cleanTitle = NotificationRedactor.redactSensitive(rawTitle)
            val cleanBody = NotificationRedactor.redactSensitive(rawBody)
            if (cleanTitle.isBlank() && cleanBody.isBlank()) return@launch

            val postedAtMs = posted.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            val actionable = NotificationRedactor.extractActionable(cleanTitle, cleanBody, appLabel, postedAtMs)
            val repo = NotificationRepository(MiriaDatabase.getInstance(applicationContext).notificationDao())
            repo.insert(
                CapturedNotification(
                    id = UUID.randomUUID().toString(),
                    packageName = pkg,
                    appLabel = appLabel,
                    title = cleanTitle.take(120),
                    body = cleanBody.take(400),
                    postedAtMs = postedAtMs,
                    category = NotificationRedactor.classifyPackage(pkg),
                    extractedHint = actionable?.title
                )
            )
            val retentionDays = settings.retentionDays.coerceIn(1, 7).toLong()
            repo.pruneOlderThan(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(retentionDays))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            val target = ComponentName(context, MiriaNotificationListener::class.java).flattenToString()
            return flat.split(':').any { it.equals(target, ignoreCase = true) || it.contains(context.packageName) }
        }

        fun openSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
