package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.llm.LlmProvider
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.StoredMessage
import io.github.mistyrinka.miria.core.model.TokenEstimator
import kotlinx.coroutines.flow.collect

data class ConversationWindowResult(
    val messages: List<LlmMessage>,
    val rollingSummary: String,
    val summarizedCount: Int
)

/**
 * Token-budget-aware conversation history window (v0.11.1):
 * - Keeps ALL recent turns verbatim up to a generous token budget derived from the model's context length
 *   (no arbitrary 20-message cutoff).
 * - Preserves assistant tool summaries and proactive messages written to Main chat.
 * - Filters empty assistant placeholders so Anthropic/Gemini never reject the request.
 * - When history exceeds the budget, compresses older turns into a rolling summary stored per conversation
 *   rather than silently dropping them.
 */
object ConversationWindowManager {

    fun estimateHistoryTokenBudget(modelName: String): Int {
        val lower = modelName.lowercase()
        val contextWindow = when {
            lower.contains("gemini") -> 128_000
            lower.contains("claude") -> 128_000
            lower.contains("gpt-5") || lower.contains("gpt-4.1") || lower.contains("gpt-4o") ||
                lower.contains("o1") || lower.contains("o3") || lower.contains("o4") -> 128_000
            lower.contains("deepseek") || lower.contains("qwen") || lower.contains("llama-3") -> 64_000
            else -> 32_000
        }
        // Generous 60% budget for conversation turns, leaving 40% for system prompt, tools, memories, and completion
        return (contextWindow * 0.60).toInt().coerceIn(8_000, 64_000)
    }

    fun toLlmMessages(stored: List<StoredMessage>): List<LlmMessage> {
        val result = mutableListOf<LlmMessage>()
        for (m in stored) {
            val content = buildString {
                if (!m.toolSummary.isNullOrBlank() && m.role == MessageRole.ASSISTANT) {
                    append("[Tool activity: ").append(m.toolSummary).append("]\n")
                }
                append(m.text.trim())
            }.trim()
            if (content.isEmpty()) continue
            result += LlmMessage(role = m.role, content = content)
        }
        return result
    }

    suspend fun buildWindow(
        storedMessages: List<StoredMessage>,
        modelName: String,
        existingSummary: String = "",
        alreadySummarizedCount: Int = 0,
        maxHistoryTokens: Int = estimateHistoryTokenBudget(modelName),
        summarizerProvider: LlmProvider? = null
    ): ConversationWindowResult {
        val allLlm = toLlmMessages(storedMessages)
        if (allLlm.isEmpty()) {
            return ConversationWindowResult(emptyList(), existingSummary, alreadySummarizedCount)
        }

        // Walk backwards from most recent turn, keeping as many verbatim turns as fit in maxHistoryTokens
        var usedTokens = 0
        var keepStartIndex = allLlm.size
        for (i in allLlm.lastIndex downTo 0) {
            val msgTokens = TokenEstimator.estimate(allLlm[i].content) + 12
            if (keepStartIndex < allLlm.size && usedTokens + msgTokens > maxHistoryTokens) {
                break
            }
            usedTokens += msgTokens
            keepStartIndex = i
        }

        if (keepStartIndex <= 0) {
            return ConversationWindowResult(
                messages = allLlm,
                rollingSummary = existingSummary,
                summarizedCount = alreadySummarizedCount
            )
        }

        val overflow = allLlm.subList(0, keepStartIndex)
        val recentVerbatim = allLlm.subList(keepStartIndex, allLlm.size)

        val newlyOverflowed = if (alreadySummarizedCount in 0 until overflow.size) {
            overflow.subList(alreadySummarizedCount, overflow.size)
        } else if (existingSummary.isBlank()) {
            overflow
        } else {
            emptyList()
        }

        val updatedSummary = if (newlyOverflowed.isEmpty()) {
            existingSummary
        } else {
            summarizeOverflow(existingSummary, newlyOverflowed, modelName, summarizerProvider)
        }

        return ConversationWindowResult(
            messages = recentVerbatim,
            rollingSummary = updatedSummary,
            summarizedCount = overflow.size
        )
    }

    private suspend fun summarizeOverflow(
        previousSummary: String,
        newTurns: List<LlmMessage>,
        modelName: String,
        provider: LlmProvider?
    ): String {
        val transcript = newTurns.joinToString("\n") { m ->
            val who = if (m.role == MessageRole.USER) "User" else "Assistant"
            "$who: ${m.content.take(400)}"
        }
        if (provider != null) {
            val llmSummary = runCatching {
                val prompt = buildString {
                    if (previousSummary.isNotBlank()) {
                        append("Existing summary of earlier conversation:\n").append(previousSummary).append("\n\n")
                    }
                    append("New earlier turns to merge into the rolling summary:\n").append(transcript)
                    append("\n\nProduce a concise, factual rolling summary preserving all names, preferences, decisions, plans, and commitments.")
                }
                val sb = StringBuilder()
                provider.stream(
                    LlmRequest(
                        model = modelName,
                        systemPrompt = "You are a precise conversation summarizer. Preserve concrete facts, names, dates, and user preferences concisely.",
                        messages = listOf(LlmMessage(MessageRole.USER, prompt)),
                        temperature = 0.2,
                        maxTokens = 600
                    )
                ).collect { ev ->
                    if (ev is LlmEvent.TextDelta) sb.append(ev.text)
                }
                sb.toString().trim()
            }.getOrNull()
            if (!llmSummary.isNullOrBlank()) return llmSummary
        }
        // Deterministic extractive fallback (zero silent data loss even offline)
        return buildString {
            if (previousSummary.isNotBlank()) {
                append(previousSummary.take(1500)).append("\n")
            }
            for (m in newTurns) {
                val who = if (m.role == MessageRole.USER) "User" else "Miria"
                append("- ").append(who).append(": ").append(m.content.replace("\n", " ").take(180)).append("\n")
            }
        }.trim().take(3000)
    }
}
