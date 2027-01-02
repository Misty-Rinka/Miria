package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.llm.LlmProvider
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.StoredMessage
import io.github.mistyrinka.miria.core.model.TokenEstimator
import io.github.mistyrinka.miria.core.model.TokenUsage
import kotlinx.coroutines.flow.collect

data class TokenSaverConfig(
    val enabled: Boolean = false,
    val recentTurns: Int = DEFAULT_RECENT_TURNS,
    val maxToolOutputChars: Int = 220,
    val maxSnapshotChars: Int = 280
) {
    val clampedRecentTurns: Int
        get() = recentTurns.coerceIn(MIN_RECENT_TURNS, MAX_RECENT_TURNS)

    companion object {
        const val MIN_RECENT_TURNS = 2
        const val MAX_RECENT_TURNS = 12
        const val DEFAULT_RECENT_TURNS = 6
        const val TOKEN_SAVER_RECALL_TOP_K = 3
        const val DEFAULT_RECALL_TOP_K = 6
    }
}

data class ConversationWindowResult(
    val messages: List<LlmMessage>,
    val rollingSummary: String,
    val summarizedCount: Int,
    val lastSummarizedMessageId: String? = null,
    val pendingOverflowForBackground: List<StoredMessage> = emptyList(),
    val newWatermarkMessageId: String? = null,
    val estimatedRawTokens: Int = 0,
    val estimatedSentTokens: Int = 0,
    val estimatedSavedTokens: Int = 0
)

data class IncrementalSummaryResult(
    val summary: String,
    val summarizedCount: Int,
    val lastSummarizedMessageId: String?,
    val usage: TokenUsage? = null
)

/**
 * Token-budget-aware conversation history window (v0.11.1 + v0.12.0 Token-Saving Mode):
 * - Standard mode: keeps ALL recent turns verbatim up to a generous token budget derived from the
 *   model's context length, compressing overflow into a rolling summary.
 * - Token-Saving Mode: keeps only the last N turns verbatim (default 6, adjustable 2..12) + cached
 *   incremental rolling summary with a message-id watermark, truncates long tool outputs & page
 *   snapshots in history, never blocks the next send on summarization, and estimates tokens saved.
 */
object ConversationWindowManager {

    const val SUMMARY_SYSTEM_PROMPT =
        "You are a precise incremental conversation summarizer. " +
        "Merge new conversation turns into the existing rolling summary concisely and factually. " +
        "You MUST preserve: " +
        "(1) Facts: concrete statements and context established; " +
        "(2) Decisions: choices made, plans, and commitments; " +
        "(3) Names: people, places, organizations, projects, and tools; " +
        "(4) Numbers: dates, times, prices, counts, versions, and identifiers; " +
        "(5) Open questions: unresolved questions or pending follow-ups; " +
        "(6) User preferences: likes, dislikes, habits, tone/language preferences, and constraints. " +
        "Use compact structured sections. Never invent facts and never use emoji."

    fun buildIncrementalSummaryPrompt(
        previousSummary: String,
        newTurns: List<LlmMessage>
    ): String {
        val transcript = newTurns.joinToString("\n") { m ->
            val who = if (m.role == MessageRole.USER) "User" else "Assistant"
            "$who: ${m.content.take(500)}"
        }
        return buildString {
            if (previousSummary.isNotBlank()) {
                append("[Existing Rolling Summary]\n")
                append(previousSummary.trim())
                append("\n\n")
            }
            append("[New Turns to Fold In]\n")
            append(transcript)
            append("\n\n")
            append(
                "Update the rolling summary incrementally by folding in only the new turns above. " +
                "Preserve all facts, decisions, names, numbers, open questions, and user preferences " +
                "under concise headings (Facts, Decisions, Names & Numbers, Open Questions, User Preferences)."
            )
        }
    }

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
        return (contextWindow * 0.60).toInt().coerceIn(8_000, 64_000)
    }

    private val snapshotTagRegex = Regex(
        "<(untrusted_page_data|untrusted_screen_data|untrusted_mcp_data)>([\\s\\S]*?)</\\1>",
        RegexOption.IGNORE_CASE
    )

    fun truncateForTokenSaver(
        text: String,
        toolSummary: String?,
        config: TokenSaverConfig
    ): Pair<String, String?> {
        val shortTool = toolSummary?.trim()?.let { ts ->
            if (ts.length > config.maxToolOutputChars) {
                ts.take(config.maxToolOutputChars).trimEnd() + " ... [truncated ${ts.length - config.maxToolOutputChars} chars]"
            } else ts
        }

        var processed = snapshotTagRegex.replace(text) { match ->
            val tag = match.groupValues[1]
            val body = match.groupValues[2].trim()
            if (body.length <= config.maxSnapshotChars) {
                match.value
            } else {
                val preview = body.replace(Regex("\\s+"), " ").take(config.maxSnapshotChars).trimEnd()
                "<$tag>$preview ... [snapshot truncated: ${body.length} chars]</$tag>"
            }
        }

        if (processed.length > config.maxSnapshotChars * 4 &&
            (processed.contains("[Tool") || processed.contains("Snapshot") || processed.contains("http://") || processed.contains("https://"))
        ) {
            val maxLen = config.maxSnapshotChars * 3
            if (processed.length > maxLen) {
                processed = processed.take(maxLen).trimEnd() +
                    " ... [tool output truncated: ${processed.length - maxLen} chars]"
            }
        }
        return processed to shortTool
    }

    fun toLlmMessages(
        stored: List<StoredMessage>,
        tokenSaver: TokenSaverConfig = TokenSaverConfig(enabled = false)
    ): List<LlmMessage> {
        val result = mutableListOf<LlmMessage>()
        for (m in stored) {
            val (msgText, msgTool) = if (tokenSaver.enabled) {
                truncateForTokenSaver(m.text, m.toolSummary, tokenSaver)
            } else {
                m.text to m.toolSummary
            }
            val content = buildString {
                if (!msgTool.isNullOrBlank() && m.role == MessageRole.ASSISTANT) {
                    append("[Tool activity: ").append(msgTool).append("]\n")
                }
                append(msgText.trim())
            }.trim()
            if (content.isEmpty()) continue
            result += LlmMessage(role = m.role, content = content)
        }
        return result
    }

    /**
     * Returns the index in [stored] where the last [recentTurns] turns begin.
     * Each USER message starts a turn; assistant replies (and trailing proactive messages) stay with their turn.
     */
    internal fun findRecentTurnsStartIndex(stored: List<StoredMessage>, recentTurns: Int): Int {
        if (stored.isEmpty()) return 0
        val targetTurns = recentTurns.coerceIn(TokenSaverConfig.MIN_RECENT_TURNS, TokenSaverConfig.MAX_RECENT_TURNS)
        var userTurnsSeen = 0
        var startIdx = stored.size
        for (i in stored.lastIndex downTo 0) {
            startIdx = i
            if (stored[i].role == MessageRole.USER) {
                userTurnsSeen++
                if (userTurnsSeen >= targetTurns) {
                    break
                }
            }
        }
        return startIdx
    }

    /**
     * Given [overflow] stored messages and an optional watermark [lastSummarizedMessageId] (or fallback [alreadySummarizedCount]),
     * returns only the newly overflowed messages after the watermark.
     */
    internal fun selectNewlyOverflowed(
        overflow: List<StoredMessage>,
        lastSummarizedMessageId: String?,
        alreadySummarizedCount: Int,
        existingSummary: String
    ): List<StoredMessage> {
        if (overflow.isEmpty()) return emptyList()
        if (!lastSummarizedMessageId.isNullOrBlank()) {
            val watermarkIdx = overflow.indexOfLast { it.id == lastSummarizedMessageId }
            if (watermarkIdx >= 0) {
                return if (watermarkIdx + 1 < overflow.size) {
                    overflow.subList(watermarkIdx + 1, overflow.size)
                } else {
                    emptyList()
                }
            }
        }
        return when {
            alreadySummarizedCount in 0 until overflow.size -> overflow.subList(alreadySummarizedCount, overflow.size)
            existingSummary.isBlank() -> overflow
            else -> emptyList()
        }
    }

    suspend fun buildWindow(
        storedMessages: List<StoredMessage>,
        modelName: String,
        existingSummary: String = "",
        alreadySummarizedCount: Int = 0,
        lastSummarizedMessageId: String? = null,
        maxHistoryTokens: Int = estimateHistoryTokenBudget(modelName),
        summarizerProvider: LlmProvider? = null,
        tokenSaver: TokenSaverConfig = TokenSaverConfig(enabled = false),
        nonBlocking: Boolean = tokenSaver.enabled,
        rawSystemPromptTokens: Int = 0,
        sentSystemPromptTokens: Int = 0
    ): ConversationWindowResult {
        val nonEmptyStored = storedMessages.filter {
            it.text.isNotBlank() || (!it.toolSummary.isNullOrBlank() && it.role == MessageRole.ASSISTANT)
        }
        if (nonEmptyStored.isEmpty()) {
            return ConversationWindowResult(
                messages = emptyList(),
                rollingSummary = existingSummary,
                summarizedCount = alreadySummarizedCount,
                lastSummarizedMessageId = lastSummarizedMessageId
            )
        }

        val rawLlm = toLlmMessages(nonEmptyStored, TokenSaverConfig(enabled = false))
        val estimatedRawHistoryTokens = rawLlm.sumOf { TokenEstimator.estimate(it.content) + 12 }
        val estimatedRawTotal = estimatedRawHistoryTokens + rawSystemPromptTokens

        val effectiveLlm = if (tokenSaver.enabled) {
            toLlmMessages(nonEmptyStored, tokenSaver)
        } else {
            rawLlm
        }

        // Determine verbatim tail start index
        var usedTokens = 0
        var budgetStartIndex = effectiveLlm.size
        for (i in effectiveLlm.lastIndex downTo 0) {
            val msgTokens = TokenEstimator.estimate(effectiveLlm[i].content) + 12
            if (budgetStartIndex < effectiveLlm.size && usedTokens + msgTokens > maxHistoryTokens) {
                break
            }
            usedTokens += msgTokens
            budgetStartIndex = i
        }

        val keepStartIndex = if (tokenSaver.enabled) {
            val turnStart = findRecentTurnsStartIndex(nonEmptyStored, tokenSaver.clampedRecentTurns)
            maxOf(budgetStartIndex, turnStart)
        } else {
            budgetStartIndex
        }

        if (keepStartIndex <= 0) {
            val sentHistoryTokens = effectiveLlm.sumOf { TokenEstimator.estimate(it.content) + 12 }
            val summaryTokens = if (existingSummary.isBlank()) 0 else TokenEstimator.estimate(existingSummary) + 16
            val estimatedSentTotal = sentHistoryTokens + summaryTokens + sentSystemPromptTokens
            return ConversationWindowResult(
                messages = effectiveLlm,
                rollingSummary = existingSummary,
                summarizedCount = alreadySummarizedCount,
                lastSummarizedMessageId = lastSummarizedMessageId,
                estimatedRawTokens = estimatedRawTotal,
                estimatedSentTokens = estimatedSentTotal,
                estimatedSavedTokens = (estimatedRawTotal - estimatedSentTotal).coerceAtLeast(0)
            )
        }

        val overflowStored = nonEmptyStored.subList(0, keepStartIndex)
        val recentVerbatim = effectiveLlm.subList(keepStartIndex, effectiveLlm.size)
        val newlyOverflowedStored = selectNewlyOverflowed(
            overflow = overflowStored,
            lastSummarizedMessageId = lastSummarizedMessageId,
            alreadySummarizedCount = alreadySummarizedCount,
            existingSummary = existingSummary
        )
        val newWatermark = overflowStored.lastOrNull()?.id

        val effectiveSummary: String
        val persistedCount: Int
        val persistedWatermark: String?
        val pendingForBg: List<StoredMessage>

        if (newlyOverflowedStored.isEmpty()) {
            effectiveSummary = existingSummary
            persistedCount = maxOf(alreadySummarizedCount, overflowStored.size)
            persistedWatermark = lastSummarizedMessageId ?: newWatermark
            pendingForBg = emptyList()
        } else if (nonBlocking) {
            // Non-blocking send path: fold newly overflowed turns with zero-latency deterministic fallback
            // for THIS request, and defer LLM incremental summarization to background after reply.
            val newOverflowLlm = toLlmMessages(newlyOverflowedStored, tokenSaver)
            effectiveSummary = extractiveFallbackSummary(existingSummary, newOverflowLlm)
            persistedCount = alreadySummarizedCount
            persistedWatermark = lastSummarizedMessageId
            pendingForBg = newlyOverflowedStored
        } else {
            val newOverflowLlm = toLlmMessages(newlyOverflowedStored, tokenSaver)
            val updated = summarizeOverflow(existingSummary, newOverflowLlm, modelName, summarizerProvider)
            effectiveSummary = updated.first
            persistedCount = overflowStored.size
            persistedWatermark = newWatermark
            pendingForBg = emptyList()
        }

        val sentHistoryTokens = recentVerbatim.sumOf { TokenEstimator.estimate(it.content) + 12 }
        val summaryTokens = if (effectiveSummary.isBlank()) 0 else TokenEstimator.estimate(effectiveSummary) + 16
        val estimatedSentTotal = sentHistoryTokens + summaryTokens + sentSystemPromptTokens

        return ConversationWindowResult(
            messages = recentVerbatim,
            rollingSummary = effectiveSummary,
            summarizedCount = persistedCount,
            lastSummarizedMessageId = persistedWatermark,
            pendingOverflowForBackground = pendingForBg,
            newWatermarkMessageId = newWatermark,
            estimatedRawTokens = estimatedRawTotal,
            estimatedSentTokens = estimatedSentTotal,
            estimatedSavedTokens = (estimatedRawTotal - estimatedSentTotal).coerceAtLeast(0)
        )
    }

    /**
     * Background incremental summary updater called after a reply finishes (never blocking the next send).
     * Folds only newly overflowed messages past [lastSummarizedMessageId] into [existingSummary],
     * using [summarizerProvider] + [summarizerModel] (with deterministic offline fallback).
     */
    suspend fun updateRollingSummaryIncremental(
        storedMessages: List<StoredMessage>,
        existingSummary: String,
        alreadySummarizedCount: Int,
        lastSummarizedMessageId: String?,
        tokenSaver: TokenSaverConfig,
        summarizerModel: String,
        summarizerProvider: LlmProvider?
    ): IncrementalSummaryResult? {
        val nonEmptyStored = storedMessages.filter {
            it.text.isNotBlank() || (!it.toolSummary.isNullOrBlank() && it.role == MessageRole.ASSISTANT)
        }
        if (nonEmptyStored.isEmpty()) return null

        val keepStartIndex = findRecentTurnsStartIndex(nonEmptyStored, tokenSaver.clampedRecentTurns)
        if (keepStartIndex <= 0) return null

        val overflowStored = nonEmptyStored.subList(0, keepStartIndex)
        val newlyOverflowed = selectNewlyOverflowed(
            overflow = overflowStored,
            lastSummarizedMessageId = lastSummarizedMessageId,
            alreadySummarizedCount = alreadySummarizedCount,
            existingSummary = existingSummary
        )
        if (newlyOverflowed.isEmpty()) return null

        val newLlm = toLlmMessages(newlyOverflowed, tokenSaver)
        val (updatedText, usage) = summarizeOverflow(existingSummary, newLlm, summarizerModel, summarizerProvider)
        return IncrementalSummaryResult(
            summary = updatedText,
            summarizedCount = overflowStored.size,
            lastSummarizedMessageId = overflowStored.lastOrNull()?.id,
            usage = usage
        )
    }

    internal fun extractiveFallbackSummary(
        previousSummary: String,
        newTurns: List<LlmMessage>
    ): String = buildString {
        if (previousSummary.isNotBlank()) {
            append(previousSummary.take(1500)).append("\n")
        }
        for (m in newTurns) {
            val who = if (m.role == MessageRole.USER) "User" else "Miria"
            append("- ").append(who).append(": ").append(m.content.replace("\n", " ").take(180)).append("\n")
        }
    }.trim().take(3000)

    private suspend fun summarizeOverflow(
        previousSummary: String,
        newTurns: List<LlmMessage>,
        modelName: String,
        provider: LlmProvider?
    ): Pair<String, TokenUsage?> {
        if (provider != null) {
            var usage: TokenUsage? = null
            val llmSummary = runCatching {
                val prompt = buildIncrementalSummaryPrompt(previousSummary, newTurns)
                val sb = StringBuilder()
                provider.stream(
                    LlmRequest(
                        model = modelName,
                        systemPrompt = SUMMARY_SYSTEM_PROMPT,
                        messages = listOf(LlmMessage(MessageRole.USER, prompt)),
                        temperature = 0.2,
                        maxTokens = 600
                    )
                ).collect { ev ->
                    when (ev) {
                        is LlmEvent.TextDelta -> sb.append(ev.text)
                        is LlmEvent.Finished -> if (ev.usage != null) usage = ev.usage
                        else -> Unit
                    }
                }
                val text = sb.toString().trim()
                if (usage == null && text.isNotEmpty()) {
                    val pTok = TokenEstimator.estimate(SUMMARY_SYSTEM_PROMPT) + TokenEstimator.estimate(prompt)
                    val cTok = TokenEstimator.estimate(text)
                    usage = TokenUsage(pTok, cTok, pTok + cTok, estimated = true)
                }
                text
            }.getOrNull()
            if (!llmSummary.isNullOrBlank()) return llmSummary to usage
        }
        return extractiveFallbackSummary(previousSummary, newTurns) to null
    }
}
