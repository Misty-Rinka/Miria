package io.github.mistyrinka.miria

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.mistyrinka.miria.core.model.ProactiveType
import io.github.mistyrinka.miria.proactive.ProactiveEngine
import io.github.mistyrinka.miria.proactive.ProactiveNotifier

/**
 * Legacy worker name kept so existing WorkManager records upgrade cleanly;
 * all weather reminders now flow through ProactiveEngine and ProactiveScheduler.
 */
class WeatherReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            ProactiveEngine.runEvaluation(applicationContext, ProactiveType.WEATHER)
            Result.success()
        } catch (_: Exception) {
            Result.success()
        }
    }

    companion object {
        private const val WORK = "miria_weather_reminders"

        fun canNotify(context: Context): Boolean = ProactiveNotifier.canNotify(context)

        fun sync(context: Context, enabled: Boolean) {
            // Cancel any legacy standalone periodic worker; ProactiveScheduler manages weather checks.
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK)
        }
    }
}
