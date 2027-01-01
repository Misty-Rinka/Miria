package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

enum class MessageRole {
    SYSTEM,
    USER,
    ASSISTANT,
    TOOL
}

@Serializable
data class ToolCall(
    val id: String,
    val name: String,
    val argumentsJson: String
)

@Serializable
data class LlmMessage(
    val role: MessageRole,
    val content: String = "",
    val toolCalls: List<ToolCall> = emptyList(),
    val toolCallId: String? = null,
    val toolName: String? = null
)

enum class ToolRisk {
    READ_ONLY,
    LOCAL_WRITE,
    EXTERNAL_ACTION,
    IRREVERSIBLE
}

@Serializable
data class ToolDefinition(
    val name: String,
    val description: String,
    val parametersJsonSchema: String,
    val risk: ToolRisk = ToolRisk.READ_ONLY
)

data class ToolResult(
    val toolCallId: String,
    val toolName: String,
    val content: String,
    val isError: Boolean = false
)

data class ModelCapabilities(
    val supportsTools: Boolean = true,
    val supportsVision: Boolean = false,
    val supportsReasoning: Boolean = false,
    val contextWindow: Int = 128_000
)

data class LlmRequest(
    val model: String,
    val systemPrompt: String = "",
    val messages: List<LlmMessage>,
    val tools: List<ToolDefinition> = emptyList(),
    val temperature: Double = 0.7,
    val maxTokens: Int = 2048
)

enum class StopReason {
    END_TURN,
    TOOL_USE,
    MAX_TOKENS,
    CANCELLED,
    UNKNOWN
}

data class TokenUsage(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = promptTokens + completionTokens,
    val estimated: Boolean = false
) {
    operator fun plus(other: TokenUsage): TokenUsage = TokenUsage(
        promptTokens = promptTokens + other.promptTokens,
        completionTokens = completionTokens + other.completionTokens,
        totalTokens = totalTokens + other.totalTokens,
        estimated = estimated || other.estimated
    )
}

/** Lightweight character-based token estimate used when a provider omits usage data. */
object TokenEstimator {
    fun estimate(text: String): Int {
        if (text.isEmpty()) return 0
        var cjk = 0
        var other = 0
        for (ch in text) {
            val c = ch.code
            val isCjk = c in 0x2E80..0x9FFF || c in 0xAC00..0xD7AF || c in 0xF900..0xFAFF || c in 0xFF00..0xFFEF
            if (isCjk) cjk++ else other++
        }
        return (cjk + (other + 3) / 4).coerceAtLeast(1)
    }

    fun estimateRequest(request: LlmRequest, outputText: String, toolArgsChars: Int = 0): TokenUsage {
        val promptChars = request.systemPrompt + request.messages.joinToString("") { it.content + it.toolCalls.joinToString("") { tc -> tc.argumentsJson } }
        val prompt = estimateTokens(promptChars)
        val completion = estimateTokens(outputText) + (toolArgsChars + 3) / 4
        return TokenUsage(prompt, completion, prompt + completion, estimated = true)
    }

    private fun estimateTokens(text: String) = estimate(text)
}

sealed interface LlmError {
    val message: String

    data class Network(override val message: String) : LlmError
    data class Auth(override val message: String, val httpCode: Int = 401) : LlmError
    data class RateLimited(override val message: String, val retryAfterSeconds: Long? = null) : LlmError
    data class Server(override val message: String, val httpCode: Int = 500) : LlmError
    data class InvalidRequest(override val message: String, val httpCode: Int = 400) : LlmError
    data class Parse(override val message: String) : LlmError
}

sealed interface LlmEvent {
    data object Started : LlmEvent
    data class TextDelta(val text: String) : LlmEvent
    data class ReasoningDelta(val text: String) : LlmEvent
    data class ToolCallStarted(val index: Int, val id: String, val name: String) : LlmEvent
    data class ToolCallArgsDelta(val index: Int, val delta: String) : LlmEvent
    data class ToolCallFinished(val index: Int) : LlmEvent
    data class Finished(
        val reason: StopReason = StopReason.END_TURN,
        val usage: TokenUsage? = null
    ) : LlmEvent
    data class Failed(val error: LlmError) : LlmEvent
}
