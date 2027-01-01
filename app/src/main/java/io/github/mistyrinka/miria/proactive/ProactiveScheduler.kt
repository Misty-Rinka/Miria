package io.github.mistyrinka.miria.proactive

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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
}
