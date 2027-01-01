package io.github.mistyrinka.miria.proactive

import android.content.Context
import io.github.mistyrinka.miria.core.designsystem.R as DesignR
import io.github.mistyrinka.miria.core.model.*
import io.github.mistyrinka.miria.data.*
import io.github.mistyrinka.miria.ui.screens.dailyQuestionIndex
import io.github.mistyrinka.miria.ui.screens.dailyQuestions
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object ProactiveEngine {

    suspend fun runEvaluation(
        context: Context,
        requestedType: ProactiveType? = null
    ) {
        val appContext = context.applicationContext
        val proactivePrefs = ProactivePreferences(appContext)
        val settings = proactivePrefs.currentSettings()
        if (!settings.enabled) return

        val language = MiriaLanguagePreferences(appContext).languageOptionFlow.first()
        val localized = MiriaLanguagePreferences.createLocalizedContext(appContext, language)
        val db = MiriaDatabase.getInstance(appContext)
        val logRepo = ProactiveLogRepository(db.proactiveLogDao())
        val appPrefs = MiriaAppPreferences(appContext)
        val convRepo = ConversationRepository(db.conversationDao())
        val session = ConversationSession(convRepo, appPrefs.activeConversationStore)
        val memoryStore = RoomMemoryStore(db.memoryDao())
        val todoRepo = TodoRepository(db.todoDao())
        val calendarRepo = CalendarRepository(appContext)
        val notifRepo = NotificationRepository(db.notificationDao())
        val weatherPrefs = WeatherPreferences(appContext)
        val now = ZonedDateTime.now()
        val nowMs = now.toInstant().toEpochMilli()
        val today = now.toLocalDate()
        val recentLogs = logRepo.listSince(nowMs - TimeUnit.DAYS.toMillis(14))

        val candidates = collectCandidates(
            appContext = appContext,
            localized = localized,
            settings = settings,
            proactivePrefs = proactivePrefs,
            weatherPrefs = weatherPrefs,
            memoryStore = memoryStore,
            todoRepo = todoRepo,
            calendarRepo = calendarRepo,
            notifRepo = notifRepo,
            convRepo = convRepo,
            session = session,
            now = now,
            requestedType = requestedType
        )
        if (candidates.isEmpty()) return

        val decision = ProactivePolicy.evaluate(candidates, settings, now, recentLogs)
        decision.skipped.forEach { (cand, reason) ->
            if (reason != "dedupe" && reason != "type_disabled") {
                logRepo.insert(
                    ProactiveLogEntry(
                        id = UUID.randomUUID().toString(),
                        type = cand.type,
                        dedupeKey = cand.dedupeKey + ":skip:" + nowMs,
                        preview = cand.fallbackText.take(120),
                        scheduledAtMs = cand.scheduledAtMs,
                        sentAtMs = nowMs,
                        generatedByLlm = false,
                        status = ProactiveStatus.SKIPPED,
                        skipReason = reason
                    )
                )
            }
        }
        val chosen = decision.selected ?: return

        val generator = ProactiveContentGenerator(
            context = appContext,
            appPrefs = appPrefs,
            keyVault = SecureKeyVault(appContext),
            usageRepo = UsageRepository(db.usageDao())
        )
        val recentPreviews = logRepo.recentSentPreviews(limit = 5)
        val generated = generator.generate(chosen, settings, localized, recentPreviews)

        if (chosen.type == ProactiveType.USER_REMINDER) {
            chosen.facts["todo_id"]?.let { todoRepo.markReminderSent(it) }
        }
        deliverToMainChatAndNotify(
            appContext = appContext,
            localized = localized,
            settings = settings,
            type = chosen.type,
            dedupeKey = chosen.dedupeKey,
            text = generated.text,
            generatedByLlm = generated.generatedByLlm,
            scheduledAtMs = chosen.scheduledAtMs,
            session = session,
            convRepo = convRepo,
            logRepo = logRepo,
            forceNotify = false
        )
    }

    suspend fun sendTestPush(context: Context): String {
        val appContext = context.applicationContext
        val proactivePrefs = ProactivePreferences(appContext)
        val settings = proactivePrefs.currentSettings()
        val language = MiriaLanguagePreferences(appContext).languageOptionFlow.first()
        val localized = MiriaLanguagePreferences.createLocalizedContext(appContext, language)
        val db = MiriaDatabase.getInstance(appContext)
        val logRepo = ProactiveLogRepository(db.proactiveLogDao())
        val appPrefs = MiriaAppPreferences(appContext)
        val convRepo = ConversationRepository(db.conversationDao())
        val session = ConversationSession(convRepo, appPrefs.activeConversationStore)
        val nowMs = System.currentTimeMillis()
        val fallback = localized.getString(DesignR.string.proactive_tpl_test)
        val candidate = ProactiveCandidate(
            type = ProactiveType.MORNING_BRIEF,
            dedupeKey = "test:" + nowMs,
            facts = mapOf("kind" to "test_push", "note" to fallback),
            fallbackText = fallback,
            scheduledAtMs = nowMs
        )
        val generator = ProactiveContentGenerator(
            context = appContext,
            appPrefs = appPrefs,
            keyVault = SecureKeyVault(appContext),
            usageRepo = UsageRepository(db.usageDao())
        )
        val generated = generator.generate(candidate, settings, localized, emptyList())
        return deliverToMainChatAndNotify(
            appContext = appContext,
            localized = localized,
            settings = settings,
            type = ProactiveType.MORNING_BRIEF,
            dedupeKey = candidate.dedupeKey,
            text = generated.text,
            generatedByLlm = generated.generatedByLlm,
            scheduledAtMs = nowMs,
            session = session,
            convRepo = convRepo,
            logRepo = logRepo,
            forceNotify = true
        )
    }

    suspend fun deliverSnoozedPush(context: Context, logId: String) {
        val appContext = context.applicationContext
        val db = MiriaDatabase.getInstance(appContext)
        val logRepo = ProactiveLogRepository(db.proactiveLogDao())
        val entry = logRepo.getById(logId) ?: return
        val settings = ProactivePreferences(appContext).currentSettings()
        if (!settings.enabled) return
        val language = MiriaLanguagePreferences(appContext).languageOptionFlow.first()
        val localized = MiriaLanguagePreferences.createLocalizedContext(appContext, language)
        val msgId = entry.messageId ?: return
        if (!MiriaForegroundTracker.isViewingMainChat()) {
            ProactiveNotifier.show(
                context = appContext,
                localizedContext = localized,
                settings = settings,
                type = entry.type,
                logId = entry.id,
                messageId = msgId,
                text = entry.preview
            )
        }
    }

    private suspend fun deliverToMainChatAndNotify(
        appContext: Context,
        localized: Context,
        settings: ProactiveSettings,
        type: ProactiveType,
        dedupeKey: String,
        text: String,
        generatedByLlm: Boolean,
        scheduledAtMs: Long,
        session: ConversationSession,
        convRepo: ConversationRepository,
        logRepo: ProactiveLogRepository,
        forceNotify: Boolean
    ): String {
        val mainId = session.ensureMain()
        val message = convRepo.appendMessage(
            conversationId = mainId,
            role = MessageRole.ASSISTANT,
            text = text
        )
        val logId = UUID.randomUUID().toString()
        val nowMs = System.currentTimeMillis()
        logRepo.insert(
            ProactiveLogEntry(
                id = logId,
                type = type,
                dedupeKey = dedupeKey,
                preview = text.take(240),
                scheduledAtMs = scheduledAtMs,
                sentAtMs = nowMs,
                messageId = message.id,
                conversationId = mainId,
                generatedByLlm = generatedByLlm,
                status = ProactiveStatus.SENT
            )
        )
        if (forceNotify || !MiriaForegroundTracker.isViewingMainChat()) {
            ProactiveNotifier.show(
                context = appContext,
                localizedContext = localized,
                settings = settings,
                type = type,
                logId = logId,
                messageId = message.id,
                text = text
            )
        }
        return message.id
    }

    private suspend fun collectCandidates(
        appContext: Context,
        localized: Context,
        settings: ProactiveSettings,
        proactivePrefs: ProactivePreferences,
        weatherPrefs: WeatherPreferences,
        memoryStore: RoomMemoryStore,
        todoRepo: TodoRepository,
        calendarRepo: CalendarRepository,
        notifRepo: NotificationRepository,
        convRepo: ConversationRepository,
        session: ConversationSession,
        now: ZonedDateTime,
        requestedType: ProactiveType?
    ): List<ProactiveCandidate> {
        val candidates = mutableListOf<ProactiveCandidate>()
        val today = now.toLocalDate()
        val nowMs = now.toInstant().toEpochMilli()
        val locale = Locale.forLanguageTag(localized.getString(DesignR.string.miria_locale))
        val dateText = today.format(DateTimeFormatter.ofPattern("M/d (EEE)", locale))

        val weatherSettings = weatherPrefs.flow.first()
        val city = weatherSettings.effectiveCity(CoarseLocation.hasPermission(appContext))
        val forecast = if (city != null) runCatching { OpenMeteoClient().forecast(city) }.getOrNull() else null
        val memories = runCatching { memoryStore.listAll() }.getOrDefault(emptyList())
        val matchedEvents = MemoryDateParser.findMatches(memories, today)

        val todayEvents = runCatching { calendarRepo.todayEvents(now.zone) }.getOrDefault(emptyList())
        val openTodos = runCatching { todoRepo.listOpen() }.getOrDefault(emptyList())
        val recentNotifs = runCatching { notifRepo.listRecent(null, nowMs - TimeUnit.HOURS.toMillis(12), 20) }.getOrDefault(emptyList())
        val notableNotifs = recentNotifs.filter { !it.extractedHint.isNullOrBlank() || it.category != NotificationCategory.OTHER }

        // 0c. Notification digest (default OFF, respects daily cap & quiet hours)
        if ((requestedType == null || requestedType == ProactiveType.NOTIFICATION_DIGEST) &&
            settings.isTypeEnabled(ProactiveType.NOTIFICATION_DIGEST) &&
            notableNotifs.isNotEmpty()
        ) {
            val apps = notableNotifs.map { it.appLabel }.distinct().take(3).joinToString("、")
            val halfDay = if (now.hour < 12) "am" else "pm"
            val fallback = localized.getString(DesignR.string.proactive_fallback_notif_digest, notableNotifs.size, apps)
            candidates += ProactiveCandidate(
                type = ProactiveType.NOTIFICATION_DIGEST,
                dedupeKey = "notif_digest:" + today + ":" + halfDay,
                facts = mapOf(
                    "count" to notableNotifs.size.toString(),
                    "apps" to apps,
                    "highlights" to notableNotifs.take(3).joinToString("; ") { it.appLabel + ": " + it.title }
                ),
                fallbackText = fallback,
                scheduledAtMs = nowMs
            )
        }

        // 0a. User-created reminders from to-dos (bypass daily cap; bypass quiet hours if explicitTime)
        val dueReminders = runCatching { todoRepo.listDueReminders(nowMs + 5 * 60_000L) }.getOrDefault(emptyList())
        for (todo in dueReminders) {
            val fallback = localized.getString(DesignR.string.proactive_fallback_reminder, todo.title)
            candidates += ProactiveCandidate(
                type = ProactiveType.USER_REMINDER,
                dedupeKey = "todo_reminder:" + todo.id,
                facts = buildMap {
                    put("todo_id", todo.id)
                    put("title", todo.title)
                    if (todo.notes.isNotBlank()) put("notes", todo.notes)
                },
                fallbackText = fallback,
                scheduledAtMs = todo.dueAtMs ?: nowMs,
                bypassDailyCap = true,
                bypassQuietHours = todo.explicitTime
            )
        }

        // 0b. Upcoming system calendar event reminders (default OFF, 15/30/60 min before)
        if ((requestedType == null || requestedType == ProactiveType.CALENDAR_EVENT) &&
            settings.isTypeEnabled(ProactiveType.CALENDAR_EVENT)
        ) {
            val leadMs = TimeUnit.MINUTES.toMillis(settings.calendarLeadMinutes.coerceIn(15, 60).toLong())
            val soon = runCatching { calendarRepo.listEvents(nowMs, nowMs + leadMs + 10 * 60_000L) }.getOrDefault(emptyList())
            for (ev in soon.filter { !it.allDay && it.startMs > nowMs }) {
                val minsLeft = ((ev.startMs - nowMs) / 60_000L).toInt().coerceAtLeast(1)
                if (minsLeft <= settings.calendarLeadMinutes + 5) {
                    val fallback = localized.getString(DesignR.string.proactive_fallback_calendar, minsLeft, ev.title)
                    candidates += ProactiveCandidate(
                        type = ProactiveType.CALENDAR_EVENT,
                        dedupeKey = "cal:" + ev.id + ":" + ev.startMs,
                        facts = buildMap {
                            put("event_title", ev.title)
                            put("minutes_until", minsLeft.toString())
                            if (ev.location.isNotBlank()) put("location", ev.location)
                        },
                        fallbackText = fallback,
                        scheduledAtMs = nowMs,
                        validUntilMs = ev.startMs
                    )
                }
            }
        }

        // 1. Morning brief
        val briefTime = ProactivePolicy.scheduledTimeFor(ProactiveType.MORNING_BRIEF, today, settings)
        val inBriefWindow = requestedType == ProactiveType.MORNING_BRIEF ||
            (briefTime != null && kotlin.math.abs((now.hour * 60 + now.minute) - briefTime.toMinutes()) <= 90)
        if (settings.isTypeEnabled(ProactiveType.MORNING_BRIEF) && inBriefWindow) {
            val weatherSummary = buildWeatherBriefSnippet(localized, city, forecast)
            val todayMem = matchedEvents.firstOrNull { it.matchKind == MemoryMatchKind.EVENT_DAY_OF }?.memory?.content
            val memSnippet = if (todayMem != null) " " + todayMem else ""
            val fallback = localized.getString(DesignR.string.proactive_tpl_morning, dateText, weatherSummary, memSnippet).trim()
            candidates += ProactiveCandidate(
                type = ProactiveType.MORNING_BRIEF,
                dedupeKey = "morning:" + today,
                facts = buildMap {
                    put("date", dateText)
                    if (weatherSummary.isNotBlank()) put("weather", weatherSummary)
                    if (todayMem != null) put("today_memory", todayMem)
                    if (todayEvents.isNotEmpty()) put("today_events", todayEvents.take(3).joinToString("; ") { it.title })
                    if (openTodos.isNotEmpty()) put("open_todos", openTodos.take(3).joinToString("; ") { it.title })
                    if (notableNotifs.isNotEmpty()) put("missed_notifications", notableNotifs.take(3).joinToString("; ") { it.appLabel + ": " + it.title })
                    forecast?.airQuality?.usAqi?.let { put("us_aqi", it.toString()) }
                    forecast?.airQuality?.maxUvToday?.let { put("max_uv", it.roundToInt().toString()) }
                },
                fallbackText = fallback,
                scheduledAtMs = nowMs
            )
        }

        // 2. Weather & Air Quality alerts (replaces standalone WeatherReminderWorker)
        if ((requestedType == null || requestedType == ProactiveType.WEATHER) &&
            settings.isTypeEnabled(ProactiveType.WEATHER) && city != null && forecast != null
        ) {
            val alerts = WeatherAlerts.evaluate(forecast)
            if (alerts.isNotEmpty()) {
                val alertTexts = alerts.map { alert ->
                    when (alert) {
                        WeatherAlert.STORM -> localized.getString(DesignR.string.weather_alert_storm)
                        WeatherAlert.RAIN -> localized.getString(DesignR.string.weather_alert_rain)
                        WeatherAlert.SNOW -> localized.getString(DesignR.string.weather_alert_snow)
                        WeatherAlert.TEMPERATURE_DROP -> localized.getString(DesignR.string.weather_alert_cold)
                        WeatherAlert.HIGH_UV -> localized.getString(DesignR.string.weather_alert_uv)
                        WeatherAlert.POOR_AIR -> localized.getString(DesignR.string.weather_alert_aqi, forecast.airQuality?.usAqi ?: 101)
                    }
                }
                val primary = alerts.first().name.lowercase()
                val halfDay = if (now.hour < 12) "am" else "pm"
                val fallback = city.name + ": " + alertTexts.joinToString(" ")
                candidates += ProactiveCandidate(
                    type = ProactiveType.WEATHER,
                    dedupeKey = "weather:" + primary + ":" + today + ":" + halfDay,
                    facts = buildMap {
                        put("city", city.name)
                        put("temperature_c", forecast.temperature.roundToInt().toString())
                        put("alerts", alertTexts.joinToString(" "))
                        forecast.airQuality?.usAqi?.let { put("us_aqi", it.toString()) }
                        forecast.airQuality?.maxUvToday?.let { put("max_uv", it.roundToInt().toString()) }
                    },
                    fallbackText = fallback,
                    scheduledAtMs = nowMs,
                    validUntilMs = nowMs + TimeUnit.HOURS.toMillis(6)
                )
            }
        }

        // 3. Birthdays & anniversaries (remind the day before)
        if ((requestedType == null || requestedType == ProactiveType.BIRTHDAY_ANNIVERSARY) &&
            settings.isTypeEnabled(ProactiveType.BIRTHDAY_ANNIVERSARY)
        ) {
            matchedEvents.filter { it.matchKind == MemoryMatchKind.BIRTHDAY_EVE }.forEach { match ->
                val fallback = localized.getString(DesignR.string.proactive_tpl_birthday_eve, match.memory.content)
                candidates += ProactiveCandidate(
                    type = ProactiveType.BIRTHDAY_ANNIVERSARY,
                    dedupeKey = "birthday:" + match.memory.id + ":" + match.eventDate.year + ":eve",
                    facts = mapOf("memory" to match.memory.content, "date" to match.eventDate.toString()),
                    fallbackText = fallback,
                    scheduledAtMs = nowMs
                )
            }
        }

        // 4. Memory follow-ups (upcoming, day-of, next-day)
        if ((requestedType == null || requestedType == ProactiveType.MEMORY_FOLLOWUP) &&
            settings.isTypeEnabled(ProactiveType.MEMORY_FOLLOWUP)
        ) {
            matchedEvents.filter { it.matchKind != MemoryMatchKind.BIRTHDAY_EVE }.forEach { match ->
                val (suffix, resId) = when (match.matchKind) {
                    MemoryMatchKind.EVENT_UPCOMING -> "upcoming" to DesignR.string.proactive_tpl_followup_upcoming
                    MemoryMatchKind.EVENT_DAY_OF -> "day-of" to DesignR.string.proactive_tpl_followup_dayof
                    MemoryMatchKind.EVENT_FOLLOWUP -> "next-day" to DesignR.string.proactive_tpl_followup_nextday
                    MemoryMatchKind.BIRTHDAY_EVE -> "eve" to DesignR.string.proactive_tpl_birthday_eve
                }
                val fallback = localized.getString(resId, match.memory.content)
                candidates += ProactiveCandidate(
                    type = ProactiveType.MEMORY_FOLLOWUP,
                    dedupeKey = "followup:" + match.memory.id + ":" + suffix,
                    facts = mapOf("memory" to match.memory.content, "timing" to suffix, "event_date" to match.eventDate.toString()),
                    fallbackText = fallback,
                    scheduledAtMs = nowMs
                )
            }
        }

        // 5. Question of the Day
        val qotdTime = ProactivePolicy.scheduledTimeFor(ProactiveType.QOTD, today, settings)
        val inQotdWindow = requestedType == ProactiveType.QOTD ||
            (qotdTime != null && kotlin.math.abs((now.hour * 60 + now.minute) - qotdTime.toMinutes()) <= 60)
        if (settings.isTypeEnabled(ProactiveType.QOTD) && inQotdWindow) {
            val answeredDay = proactivePrefs.lastQotdAnsweredEpochDay()
            if (answeredDay != today.toEpochDay()) {
                val q = dailyQuestions[dailyQuestionIndex(today)]
                val qText = localized.getString(q.question)
                val fallback = localized.getString(DesignR.string.proactive_tpl_qotd, qText)
                candidates += ProactiveCandidate(
                    type = ProactiveType.QOTD,
                    dedupeKey = "qotd:" + today,
                    facts = mapOf("question" to qText),
                    fallbackText = fallback,
                    scheduledAtMs = nowMs
                )
            }
        }

        // 6. Evening recap
        val eveningTime = ProactivePolicy.scheduledTimeFor(ProactiveType.EVENING_RECAP, today, settings)
        val inEveningWindow = requestedType == ProactiveType.EVENING_RECAP ||
            (eveningTime != null && kotlin.math.abs((now.hour * 60 + now.minute) - eveningTime.toMinutes()) <= 60)
        if (settings.isTypeEnabled(ProactiveType.EVENING_RECAP) && inEveningWindow) {
            val mainId = session.ensureMain()
            val startOfDayMs = today.atStartOfDay(now.zone).toInstant().toEpochMilli()
            val todayMsgs = convRepo.getMessages(mainId).filter { it.createdAtMs >= startOfDayMs }
            val tomorrowEvents = MemoryDateParser.findMatches(memories, today.plusDays(1))
                .filter { it.matchKind == MemoryMatchKind.EVENT_DAY_OF }
                .map { it.memory.content }
            if (todayMsgs.isNotEmpty() || tomorrowEvents.isNotEmpty() || todayEvents.isNotEmpty() || openTodos.isNotEmpty()) {
                val summary = buildString {
                    if (todayMsgs.isNotEmpty()) append(todayMsgs.last().text.take(90))
                    if (tomorrowEvents.isNotEmpty()) {
                        if (isNotEmpty()) append(" ")
                        append(tomorrowEvents.first())
                    }
                }
                val fallback = localized.getString(DesignR.string.proactive_tpl_evening, summary)
                candidates += ProactiveCandidate(
                    type = ProactiveType.EVENING_RECAP,
                    dedupeKey = "evening:" + today,
                    facts = buildMap {
                        put("date", dateText)
                        if (todayMsgs.isNotEmpty()) put("today_messages_count", todayMsgs.size.toString())
                        if (summary.isNotBlank()) put("highlights", summary)
                        if (todayEvents.isNotEmpty()) put("today_events", todayEvents.take(3).joinToString("; ") { it.title })
                        if (openTodos.isNotEmpty()) put("remaining_todos", openTodos.take(3).joinToString("; ") { it.title })
                        if (notableNotifs.isNotEmpty()) put("missed_notifications", notableNotifs.take(3).joinToString("; ") { it.appLabel + ": " + it.title })
                    },
                    fallbackText = fallback,
                    scheduledAtMs = nowMs
                )
            }
        }

        // 7. Inactivity check-in (default OFF)
        if ((requestedType == null || requestedType == ProactiveType.INACTIVITY_CHECKIN) &&
            settings.isTypeEnabled(ProactiveType.INACTIVITY_CHECKIN)
        ) {
            val mainId = session.ensureMain()
            val lastUserMsg = convRepo.getMessages(mainId).lastOrNull { it.role == MessageRole.USER }
            val thresholdMs = TimeUnit.DAYS.toMillis(settings.inactivityDaysThreshold.coerceAtLeast(1).toLong())
            if (lastUserMsg != null && nowMs - lastUserMsg.createdAtMs >= thresholdMs) {
                val weekKey = today.year.toString() + "-W" + (today.dayOfYear / 7)
                val fallback = localized.getString(DesignR.string.proactive_tpl_checkin)
                candidates += ProactiveCandidate(
                    type = ProactiveType.INACTIVITY_CHECKIN,
                    dedupeKey = "checkin:" + weekKey,
                    facts = mapOf("days_inactive" to TimeUnit.MILLISECONDS.toDays(nowMs - lastUserMsg.createdAtMs).toString()),
                    fallbackText = fallback,
                    scheduledAtMs = nowMs
                )
            }
        }

        return candidates
    }

    private fun buildWeatherBriefSnippet(
        localized: Context,
        city: WeatherCity?,
        forecast: WeatherForecast?
    ): String {
        if (city == null || forecast == null) return ""
        val cond = localized.getString(
            when {
                forecast.weatherCode == 0 || forecast.weatherCode == 1 -> DesignR.string.weather_clear
                forecast.weatherCode == 2 || forecast.weatherCode == 3 -> DesignR.string.weather_cloudy
                forecast.weatherCode == 45 || forecast.weatherCode == 48 -> DesignR.string.weather_fog
                WeatherAlerts.isRain(forecast.weatherCode) -> DesignR.string.weather_rain
                WeatherAlerts.isSnow(forecast.weatherCode) -> DesignR.string.weather_snow
                WeatherAlerts.isStorm(forecast.weatherCode) -> DesignR.string.weather_storm
                else -> DesignR.string.weather_cloudy
            }
        )
        val parts = mutableListOf(city.name + " " + forecast.temperature.roundToInt() + "°C " + cond)
        forecast.airQuality?.usAqi?.let { aqi ->
            if (aqi >= 51) parts += "AQI " + aqi
        }
        forecast.airQuality?.maxUvToday?.let { uv ->
            if (uv >= 6.0) parts += "UV " + uv.roundToInt()
        }
        return parts.joinToString(" · ") + "."
    }
}
