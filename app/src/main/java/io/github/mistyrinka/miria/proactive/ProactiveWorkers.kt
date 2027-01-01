package io.github.mistyrinka.miria.proactive

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.mistyrinka.miria.core.agent.ContextBuilder
import io.github.mistyrinka.miria.core.designsystem.R as DesignR
import io.github.mistyrinka.miria.core.llm.LlmProviderFactory
import io.github.mistyrinka.miria.core.model.*
import io.github.mistyrinka.miria.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class ProactiveWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val rawType = inputData.getString(KEY_TYPE).orEmpty()
        val type = runCatching { ProactiveType.valueOf(rawType) }.getOrNull()
        return try {
            ProactiveEngine.runEvaluation(applicationContext, type)
            // Re-arm next day alarms after scheduled run
            val settings = ProactivePreferences(applicationContext).currentSettings()
            ProactiveScheduler.sync(applicationContext, settings)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_TYPE = "proactive_type"
    }
}

class ProactiveSnoozeWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val logId = inputData.getString(KEY_LOG_ID) ?: return Result.success()
        return try {
            ProactiveEngine.deliverSnoozedPush(applicationContext, logId)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val KEY_LOG_ID = "log_id"
    }
}

class ProactiveReplyWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val logId = inputData.getString(KEY_LOG_ID) ?: return Result.success()
        val messageId = inputData.getString(KEY_MESSAGE_ID) ?: return Result.success()
        val originalText = inputData.getString(KEY_ORIGINAL_TEXT).orEmpty()
        val userReply = inputData.getString(KEY_USER_REPLY)?.trim().orEmpty()
        val type = runCatching { ProactiveType.valueOf(inputData.getString(KEY_TYPE).orEmpty()) }
            .getOrDefault(ProactiveType.MORNING_BRIEF)
        if (userReply.isBlank()) return Result.success()

        val appContext = applicationContext
        val db = MiriaDatabase.getInstance(appContext)
        val appPrefs = MiriaAppPreferences(appContext)
        val convRepo = ConversationRepository(db.conversationDao())
        val session = ConversationSession(convRepo, appPrefs.activeConversationStore)
        val proactivePrefs = ProactivePreferences(appContext)
        val settings = proactivePrefs.currentSettings()
        val language = MiriaLanguagePreferences(appContext).languageOptionFlow.first()
        val localized = MiriaLanguagePreferences.createLocalizedContext(appContext, language)

        return try {
            val mainId = session.ensureMain()
            val appSettings = appPrefs.currentSettings()
            val provider = appSettings.providers.firstOrNull { it.id == appSettings.defaultProviderId }
                ?: appSettings.providers.firstOrNull()
            val apiKey = provider?.let { SecureKeyVault(appContext).getApiKey(it.id) }.orEmpty()

            val replyText = if (!appSettings.demoModeEnabled && provider != null && apiKey.isNotBlank()) {
                val appLocale = localized.getString(DesignR.string.miria_locale)
                val systemPrompt = ContextBuilder.buildSystemPrompt(
                    characterName = "Miria",
                    recalledMemories = emptyList(),
                    appLocale = appLocale,
                    customSystemPrompt = appSettings.customSystemPrompt
                )
                val history = convRepo.getMessages(mainId).takeLast(8).map {
                    LlmMessage(it.role, it.text)
                }
                val request = LlmRequest(
                    model = provider.modelName,
                    systemPrompt = systemPrompt,
                    messages = history,
                    tools = emptyList(),
                    maxTokens = 240,
                    temperature = 0.7
                )
                val llm = LlmProviderFactory.create(provider, apiKey)
                withTimeoutOrNull(25_000L) {
                    val sb = StringBuilder()
                    var failed = false
                    llm.stream(request).collect { event ->
                        when (event) {
                            is LlmEvent.TextDelta -> sb.append(event.text)
                            is LlmEvent.Failed -> failed = true
                            else -> {}
                        }
                    }
                    sb.toString().trim().takeIf { !failed && it.isNotBlank() }
                }
            } else null

            val extras = mutableListOf(true to userReply)
            if (replyText != null) {
                val assistantMsg = convRepo.appendMessage(mainId, MessageRole.ASSISTANT, replyText)
                extras += (false to replyText)
                if (!MiriaForegroundTracker.isViewingMainChat()) {
                    ProactiveNotifier.show(
                        context = appContext,
                        localizedContext = localized,
                        settings = settings,
                        type = type,
                        logId = logId,
                        messageId = assistantMsg.id,
                        text = originalText,
                        extraMessages = extras
                    )
                }
            } else {
                val offline = localized.getString(DesignR.string.proactive_reply_saved_offline)
                extras += (false to offline)
                if (!MiriaForegroundTracker.isViewingMainChat()) {
                    ProactiveNotifier.show(
                        context = appContext,
                        localizedContext = localized,
                        settings = settings,
                        type = type,
                        logId = logId,
                        messageId = messageId,
                        text = originalText,
                        extraMessages = extras
                    )
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val KEY_LOG_ID = "log_id"
        const val KEY_MESSAGE_ID = "message_id"
        const val KEY_ORIGINAL_TEXT = "original_text"
        const val KEY_USER_REPLY = "user_reply"
        const val KEY_TYPE = "type"
    }
}
