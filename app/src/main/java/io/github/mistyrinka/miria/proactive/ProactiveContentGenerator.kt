package io.github.mistyrinka.miria.proactive

import android.content.Context
import io.github.mistyrinka.miria.core.agent.ContextBuilder
import io.github.mistyrinka.miria.core.designsystem.R as DesignR
import io.github.mistyrinka.miria.core.llm.LlmProviderFactory
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ProactiveCandidate
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.data.MiriaAppPreferences
import io.github.mistyrinka.miria.data.SecureKeyVault
import io.github.mistyrinka.miria.data.UsageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneId

data class GeneratedProactiveText(
    val text: String,
    val generatedByLlm: Boolean
)

class ProactiveContentGenerator(
    private val context: Context,
    private val appPrefs: MiriaAppPreferences,
    private val keyVault: SecureKeyVault,
    private val usageRepo: UsageRepository
) {
    suspend fun generate(
        candidate: ProactiveCandidate,
        settings: ProactiveSettings,
        localizedContext: Context,
        recentPreviews: List<String>
    ): GeneratedProactiveText {
        if (!settings.useLlmGeneration) {
            return GeneratedProactiveText(candidate.fallbackText, generatedByLlm = false)
        }
        val appSettings = appPrefs.currentSettings()
        if (appSettings.demoModeEnabled) {
            return GeneratedProactiveText(candidate.fallbackText, generatedByLlm = false)
        }
        val provider = appSettings.providers.firstOrNull { it.id == appSettings.defaultProviderId }
            ?: appSettings.providers.firstOrNull()
            ?: return GeneratedProactiveText(candidate.fallbackText, generatedByLlm = false)
        val apiKey = keyVault.getApiKey(provider.id).orEmpty()
        if (apiKey.isBlank()) {
            return GeneratedProactiveText(candidate.fallbackText, generatedByLlm = false)
        }
        val startOfDayMs = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val usedToday = usageRepo.proactiveTokensSince(startOfDayMs)
        if (usedToday >= settings.dailyTokenBudget) {
            return GeneratedProactiveText(candidate.fallbackText, generatedByLlm = false)
        }

        val appLocale = localizedContext.getString(DesignR.string.miria_locale)
        val baseSystem = ContextBuilder.buildSystemPrompt(
            characterName = "Miria",
            recalledMemories = emptyList(),
            appLocale = appLocale,
            customSystemPrompt = appSettings.customSystemPrompt
        )
        val systemPrompt = buildString {
            append(baseSystem)
            append("\n\nProactive push rules: Write one concise, calm proactive message of 1 to 3 short sentences. ")
            append("Never use emoji or emoticons. Do not invent facts; only use the provided facts. ")
            append("Match the user's app locale (" + appLocale + ") strictly.")
        }
        val userPrompt = buildString {
            append("Trigger type: ").append(candidate.type.name).append("\n")
            append("Facts:\n")
            candidate.facts.forEach { (k, v) ->
                if (v.isNotBlank()) append("- ").append(k).append(": ").append(v).append("\n")
            }
            if (recentPreviews.isNotEmpty()) {
                append("Recent proactive messages (avoid repeating phrasing):\n")
                recentPreviews.take(4).forEach { append("- ").append(it.take(120)).append("\n") }
            }
            append("Draft only the final message text.")
        }

        return try {
            val llm = LlmProviderFactory.create(provider, apiKey)
            val request = LlmRequest(
                model = provider.modelName,
                systemPrompt = systemPrompt,
                messages = listOf(LlmMessage(MessageRole.USER, userPrompt)),
                tools = emptyList(),
                maxTokens = 160,
                temperature = 0.6
            )
            val result = withTimeoutOrNull(20_000L) {
                val sb = StringBuilder()
                var promptTokens = 0
                var completionTokens = 0
                var totalTokens = 0
                var estimated = true
                var failed = false
                llm.stream(request).collect { event ->
                    when (event) {
                        is LlmEvent.TextDelta -> sb.append(event.text)
                        is LlmEvent.Finished -> {
                            val u = event.usage
                            if (u != null && u.totalTokens > 0) {
                                promptTokens = u.promptTokens
                                completionTokens = u.completionTokens
                                totalTokens = u.totalTokens
                                estimated = false
                            }
                        }
                        is LlmEvent.Failed -> failed = true
                        else -> {}
                    }
                }
                val text = sb.toString().trim()
                if (failed || text.isBlank()) null
                else {
                    if (totalTokens == 0) {
                        promptTokens = ((systemPrompt.length + userPrompt.length) / 4).coerceAtLeast(1)
                        completionTokens = (text.length / 4).coerceAtLeast(1)
                        totalTokens = promptTokens + completionTokens
                    }
                    usageRepo.record(
                        providerId = provider.id,
                        providerName = provider.displayName + " · Proactive",
                        model = provider.modelName,
                        promptTokens = promptTokens,
                        completionTokens = completionTokens,
                        totalTokens = totalTokens,
                        estimated = estimated
                    )
                    text
                }
            }
            if (result != null) GeneratedProactiveText(result, generatedByLlm = true)
            else GeneratedProactiveText(candidate.fallbackText, generatedByLlm = false)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GeneratedProactiveText(candidate.fallbackText, generatedByLlm = false)
        }
    }
}
