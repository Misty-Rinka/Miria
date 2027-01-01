package io.github.mistyrinka.miria.proactive

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ProactiveStatus
import io.github.mistyrinka.miria.core.model.ProactiveType
import io.github.mistyrinka.miria.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ProactiveAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val rawType = intent.getStringExtra(EXTRA_TYPE)
        val type = rawType?.let { runCatching { ProactiveType.valueOf(it) }.getOrNull() }
        ProactiveScheduler.enqueueOneTimeEvaluation(context, type)
    }

    companion object {
        const val ACTION_TRIGGER = "io.github.mistyrinka.miria.proactive.ACTION_TRIGGER"
        const val EXTRA_TYPE = "proactive_type"
    }
}

class ProactiveBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = ProactivePreferences(context.applicationContext).currentSettings()
                ProactiveScheduler.sync(context.applicationContext, settings)
            } finally {
                pending.finish()
            }
        }
    }
}

class ProactiveActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val logId = intent.getStringExtra(EXTRA_LOG_ID).orEmpty()
        val messageId = intent.getStringExtra(EXTRA_MESSAGE_ID).orEmpty()
        val originalText = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        val type = runCatching { ProactiveType.valueOf(intent.getStringExtra(EXTRA_TYPE).orEmpty()) }
            .getOrDefault(ProactiveType.MORNING_BRIEF)
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, ProactiveNotifier.notificationIdFor(logId))
        val appContext = context.applicationContext
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = MiriaDatabase.getInstance(appContext)
                val logRepo = ProactiveLogRepository(db.proactiveLogDao())
                val prefs = ProactivePreferences(appContext)
                when (action) {
                    ACTION_REPLY -> {
                        val replyText = RemoteInput.getResultsFromIntent(intent)
                            ?.getCharSequence(ProactiveNotifier.KEY_REPLY_TEXT)
                            ?.toString()?.trim().orEmpty()
                        if (replyText.isNotBlank()) {
                            val appPrefs = MiriaAppPreferences(appContext)
                            val convRepo = ConversationRepository(db.conversationDao())
                            val session = ConversationSession(convRepo, appPrefs.activeConversationStore)
                            val mainId = session.ensureMain()
                            convRepo.appendMessage(mainId, MessageRole.USER, replyText)
                            if (logId.isNotBlank()) logRepo.updateStatus(logId, ProactiveStatus.REPLIED)
                            prefs.recordEngaged(type)

                            val settings = prefs.currentSettings()
                            val language = MiriaLanguagePreferences(appContext).languageOptionFlow.first()
                            val localized = MiriaLanguagePreferences.createLocalizedContext(appContext, language)
                            ProactiveNotifier.show(
                                context = appContext,
                                localizedContext = localized,
                                settings = settings,
                                type = type,
                                logId = logId,
                                messageId = messageId,
                                text = originalText,
                                extraMessages = listOf(true to replyText)
                            )
                            val work = OneTimeWorkRequestBuilder<ProactiveReplyWorker>()
                                .setInputData(
                                    workDataOf(
                                        ProactiveReplyWorker.KEY_LOG_ID to logId,
                                        ProactiveReplyWorker.KEY_MESSAGE_ID to messageId,
                                        ProactiveReplyWorker.KEY_ORIGINAL_TEXT to originalText,
                                        ProactiveReplyWorker.KEY_USER_REPLY to replyText,
                                        ProactiveReplyWorker.KEY_TYPE to type.name
                                    )
                                ).build()
                            WorkManager.getInstance(appContext).enqueue(work)
                        }
                    }
                    ACTION_SNOOZE -> {
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        if (logId.isNotBlank()) {
                            logRepo.updateStatus(logId, ProactiveStatus.SNOOZED)
                            ProactiveScheduler.scheduleSnooze(appContext, logId, delayMinutes = 120L)
                        }
                    }
                    ACTION_THROTTLE -> {
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        if (logId.isNotBlank()) logRepo.updateStatus(logId, ProactiveStatus.THROTTLED)
                        prefs.throttleType(type)
                    }
                    ACTION_ACK -> {
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        if (logId.isNotBlank()) logRepo.updateStatus(logId, ProactiveStatus.OPENED)
                        prefs.recordEngaged(type)
                    }
                    ACTION_DISMISS -> {
                        if (logId.isNotBlank()) logRepo.updateStatus(logId, ProactiveStatus.DISMISSED)
                        prefs.recordIgnored(type)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REPLY = "io.github.mistyrinka.miria.proactive.ACTION_REPLY"
        const val ACTION_SNOOZE = "io.github.mistyrinka.miria.proactive.ACTION_SNOOZE"
        const val ACTION_THROTTLE = "io.github.mistyrinka.miria.proactive.ACTION_THROTTLE"
        const val ACTION_ACK = "io.github.mistyrinka.miria.proactive.ACTION_ACK"
        const val ACTION_DISMISS = "io.github.mistyrinka.miria.proactive.ACTION_DISMISS"
        const val EXTRA_LOG_ID = "log_id"
        const val EXTRA_MESSAGE_ID = "message_id"
        const val EXTRA_TYPE = "type"
        const val EXTRA_TEXT = "text"
        const val EXTRA_NOTIF_ID = "notif_id"
    }
}
