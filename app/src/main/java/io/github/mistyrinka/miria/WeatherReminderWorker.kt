package io.github.mistyrinka.miria

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import io.github.mistyrinka.miria.core.designsystem.R as DesignR
import io.github.mistyrinka.miria.core.model.WeatherAlert
import io.github.mistyrinka.miria.core.model.WeatherAlerts
import io.github.mistyrinka.miria.data.MiriaLanguagePreferences
import io.github.mistyrinka.miria.data.OpenMeteoClient
import io.github.mistyrinka.miria.data.WeatherPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class WeatherReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val prefs = WeatherPreferences(context)
        return try {
            val settings = prefs.flow.first()
            val city = settings.effectiveCity(io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(context)) ?: return Result.success()
            if (!settings.alertsEnabled || !canNotify(context)) return Result.success()

            val forecast = OpenMeteoClient().forecast(city)
            val latest = prefs.flow.first()
            if (!latest.alertsEnabled || latest.effectiveCity(io.github.mistyrinka.miria.data.CoarseLocation.hasPermission(context)) != city || !canNotify(context)) return Result.success()

            val history = context.getSharedPreferences("miria_weather_notifications", Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val alerts = WeatherAlerts.evaluate(forecast).filter { alert ->
                val key = city.name + ":" + alert.name
                now - history.getLong(key, 0L) >= TimeUnit.HOURS.toMillis(12)
            }
            if (alerts.isEmpty()) return Result.success()

            val language = MiriaLanguagePreferences(context).languageOptionFlow.first()
            val localized = MiriaLanguagePreferences.createLocalizedContext(context, language)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    localized.getString(DesignR.string.weather_alerts),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
            val text = alerts.joinToString(" ") { alert ->
                localized.getString(
                    when (alert) {
                        WeatherAlert.STORM -> DesignR.string.weather_alert_storm
                        WeatherAlert.RAIN -> DesignR.string.weather_alert_rain
                        WeatherAlert.SNOW -> DesignR.string.weather_alert_snow
                        WeatherAlert.TEMPERATURE_DROP -> DesignR.string.weather_alert_cold
                    }
                )
            }
            val intent = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(localized.getString(DesignR.string.weather_notification_title, city.name))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(intent)
                .setAutoCancel(true)
                .build()
            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return Result.success()
            NotificationManagerCompat.from(context).notify(2501, notification)
            history.edit().apply {
                alerts.forEach { putLong(city.name + ":" + it.name, now) }
            }.apply()
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val CHANNEL = "miria_weather"
        private const val WORK = "miria_weather_reminders"

        fun canNotify(context: Context): Boolean {
            val granted = android.os.Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        fun sync(context: Context, enabled: Boolean) {
            val manager = WorkManager.getInstance(context.applicationContext)
            if (enabled) {
                val request = PeriodicWorkRequestBuilder<WeatherReminderWorker>(6, TimeUnit.HOURS)
                    .setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                    )
                    .build()
                manager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
            } else {
                manager.cancelUniqueWork(WORK)
                NotificationManagerCompat.from(context).cancel(2501)
            }
        }
    }
}
