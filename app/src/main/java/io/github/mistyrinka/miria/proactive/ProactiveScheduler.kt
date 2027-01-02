package io.github.mistyrinka.miria.proactive

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.work.*
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveType
import io.github.mistyrinka.miria.data.ProactivePolicy
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object ProactiveScheduler {
    private const val PERIODIC_WORK_NAME = "miria_proactive_periodic"
    private const val LEGACY_WEATHER_WORK_NAME = "miria_weather_reminders"
    private const val ALARM_WINDOW_MS = 15L * 60L * 1000L

    fun sync(context: Context, settings: ProactiveSettings) {
        val appContext = context.applicationContext
        val wm = WorkManager.getInstance(appContext)
        // Cancel legacy standalone weather worker so all proactive pushes go through one pipeline.
        wm.cancelUniqueWork(LEGACY_WEATHER_WORK_NAME)

        if (!settings.enabled) {
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            cancelAllAlarms(appContext)
            FcmPushManager.syncTopics(appContext, settings)
            return
        }

        val periodicRequest = PeriodicWorkRequestBuilder<ProactiveWorker>(3, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest
        )

        val now = ZonedDateTime.now()
        listOf(ProactiveType.MORNING_BRIEF, ProactiveType.QOTD, ProactiveType.EVENING_RECAP).forEach { type ->
            scheduleInexactAlarm(appContext, type, ProactivePolicy.nextScheduledOccurrence(type, now, settings))
        }
        FcmPushManager.syncTopics(appContext, settings)
    }

    fun enqueueOneTimeEvaluation(context: Context, type: ProactiveType? = null) {
        val data = workDataOf(ProactiveWorker.KEY_TYPE to (type?.name ?: ""))
        val request = OneTimeWorkRequestBuilder<ProactiveWorker>()
            .setInputData(data)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueue(request)
    }

    fun scheduleSnooze(context: Context, logId: String, delayMinutes: Long = 120L) {
        val request = OneTimeWorkRequestBuilder<ProactiveSnoozeWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(workDataOf(ProactiveSnoozeWorker.KEY_LOG_ID to logId))
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "miria_snooze_" + logId,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun scheduleInexactAlarm(context: Context, type: ProactiveType, triggerAt: ZonedDateTime?) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = alarmPendingIntent(context, type)
        if (triggerAt == null) {
            alarmManager.cancel(pending)
            return
        }
        val triggerMs = triggerAt.toInstant().toEpochMilli()
        // Inexact window alarm: requires NO USE_EXACT_ALARM / SCHEDULE_EXACT_ALARM permission.
        runCatching {
            alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerMs, ALARM_WINDOW_MS, pending)
        }
    }

    private fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(ProactiveType.MORNING_BRIEF, ProactiveType.QOTD, ProactiveType.EVENING_RECAP).forEach { type ->
            alarmManager.cancel(alarmPendingIntent(context, type))
        }
    }

    private fun alarmPendingIntent(context: Context, type: ProactiveType): PendingIntent {
        val intent = Intent(context, ProactiveAlarmReceiver::class.java).apply {
            action = ProactiveAlarmReceiver.ACTION_TRIGGER
            putExtra(ProactiveAlarmReceiver.EXTRA_TYPE, type.name)
        }
        return PendingIntent.getBroadcast(
            context,
            4100 + type.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun canUseExactAlarm(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:" + context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun scheduleReminder(context: Context, todoId: String, triggerAtMs: Long, exactEnabled: Boolean) {
        val appContext = context.applicationContext
        val am = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val fireAt = triggerAtMs.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        val intent = Intent(appContext, ProactiveAlarmReceiver::class.java).apply {
            action = ProactiveAlarmReceiver.ACTION_TRIGGER
            putExtra(ProactiveAlarmReceiver.EXTRA_TYPE, ProactiveType.USER_REMINDER.name)
            putExtra("extra_todo_id", todoId)
        }
        val reqCode = 40_000 + (todoId.hashCode() and 0x7FFF)
        val pi = PendingIntent.getBroadcast(
            appContext,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val useExact = exactEnabled && canUseExactAlarm(appContext)
        try {
            if (useExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fireAt, pi)
            } else {
                am.setWindow(AlarmManager.RTC_WAKEUP, fireAt, 5L * 60L * 1000L, pi)
            }
        } catch (_: SecurityException) {
            am.setWindow(AlarmManager.RTC_WAKEUP, fireAt, 5L * 60L * 1000L, pi)
        }
    }
}
