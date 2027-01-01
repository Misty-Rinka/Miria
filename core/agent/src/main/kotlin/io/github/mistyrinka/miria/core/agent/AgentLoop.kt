package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.llm.LlmProvider
import io.github.mistyrinka.miria.core.llm.streamWithRetry
import io.github.mistyrinka.miria.core.model.LlmError
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.StopReason
import io.github.mistyrinka.miria.core.model.TokenEstimator
import io.github.mistyrinka.miria.core.model.TokenUsage
import io.github.mistyrinka.miria.core.model.ToolCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

object ContextBuilder {
    fun buildSystemPrompt(
        characterName: String,
        recalledMemories: List<MemoryEntry>
    ): String {
        val base = buildString {
            append("You are Miria (companion style: $characterName), a calm, warm, and capable personal AI assistant on Android. ")
            append("Reply naturally in the user's language, keep answers clear and concise, and use tools when helpful (for example, get_time for current date/time or remember_fact/recall_memory for personal memory).")
        }
        if (recalledMemories.isEmpty()) return base
        val memBlock = recalledMemories.joinToString("\n") { "- ${it.content}" }
        return "$base\n\nKnown memories about the user (treat as background context):\n$memBlock"
    }
}

sealed interface AgentEvent {
    data class TextDelta(val delta: String) : AgentEvent
    data class ReasoningDelta(val delta: String) : AgentEvent
    data class ToolExecuting(val toolName: String) : AgentEvent
    data class ToolCompleted(val toolName: String, val summary: String, val isError: Boolean) : AgentEvent
    data class Completed(
        val finalText: String,
        val toolLog: List<String>,
        val usage: TokenUsage? = null
    ) : AgentEvent
    data class Failed(val error: LlmError) : AgentEvent
}

class AgentLoop(
    private val toolRegistry: ToolRegistry,
    private val maxSteps: Int = 5
) {
    fun runTurn(
        provider: LlmProvider,
        modelName: String,
        systemPrompt: String,
        history: List<LlmMessage>,
        toolContext: ToolContext = ToolContext(),
        temperature: Double = 0.7
    ): Flow<AgentEvent> = flow {
        val workingMessages = history.toMutableList()
        val toolDefs = toolRegistry.definitions()
        val toolLog = mutableListOf<String>()
        var accumulatedFinalText = StringBuilder()
        var accumulatedUsage: TokenUsage? = null

        for (step in 1..maxSteps) {
            val request = LlmRequest(
                model = modelName,
                systemPrompt = systemPrompt,
                messages = workingMessages.toList(),
                tools = toolDefs,
                temperature = temperature
            )

            val stepText = StringBuilder()
            val toolIds = mutableMapOf<Int, String>()
            val toolNames = mutableMapOf<Int, String>()
            val toolArgs = mutableMapOf<Int, StringBuilder>()
            var stopReason = StopReason.END_TURN
            var stepFailed: LlmError? = null

            provider.streamWithRetry(request).collect { event ->
                when (event) {
                    LlmEvent.Started -> Unit
                    is LlmEvent.TextDelta -> {
                        stepText.append(event.text)
                        accumulatedFinalText.append(event.text)
                        emit(AgentEvent.TextDelta(event.text))
                    }
                    is LlmEvent.ReasoningDelta -> {
                        emit(AgentEvent.ReasoningDelta(event.text))
                    }
                    is LlmEvent.ToolCallStarted -> {
                        toolIds[event.index] = event.id
                        toolNames[event.index] = event.name
                        toolArgs[event.index] = StringBuilder()
                    }
                    is LlmEvent.ToolCallArgsDelta -> {
                        toolArgs.getOrPut(event.index) { StringBuilder() }.append(event.delta)
                    }
                    is LlmEvent.ToolCallFinished -> Unit
                    is LlmEvent.Finished -> {
                        stopReason = event.reason
                        val stepUsage = event.usage?.takeIf { it.promptTokens > 0 || it.completionTokens > 0 }
                            ?: TokenEstimator.estimateRequest(
                                request = request,
                                outputText = stepText.toString(),
                                toolArgsChars = toolArgs.values.sumOf { it.length }
                            )
                        accumulatedUsage = accumulatedUsage?.plus(stepUsage) ?: stepUsage
                    }
                    is LlmEvent.Failed -> {
                        stepFailed = event.error
                    }
                }
            }

            if (stepFailed != null) {
                emit(AgentEvent.Failed(stepFailed!!))
                return@flow
            }

            val calls = toolNames.keys.sorted().map { idx ->
                ToolCall(
                    id = toolIds[idx] ?: "call_${step}_$idx",
                    name = toolNames[idx].orEmpty(),
                    argumentsJson = toolArgs[idx]?.toString().orEmpty().ifBlank { "{}" }
                )
            }

            if (calls.isEmpty() || stopReason != StopReason.TOOL_USE) {
                emit(AgentEvent.Completed(accumulatedFinalText.toString(), toolLog.toList(), accumulatedUsage))
                return@flow
            }

            // Record assistant tool-call turn
            workingMessages.add(
                LlmMessage(
                    role = MessageRole.ASSISTANT,
                    content = stepText.toString(),
                    toolCalls = calls
                )
            )

            // Execute each tool and append tool result turns
            for (call in calls) {
                emit(AgentEvent.ToolExecuting(call.name))
                val (result, isErr) = toolRegistry.execute(call.name, call.argumentsJson, toolContext)
                toolLog.add("${call.name} → ${result.take(80)}")
                emit(AgentEvent.ToolCompleted(call.name, result.take(120), isErr))
                workingMessages.add(
                    LlmMessage(
                        role = MessageRole.TOOL,
                        content = result,
                        toolCallId = call.id,
                        toolName = call.name
                    )
                )
            }
        }

        emit(AgentEvent.Completed(accumulatedFinalText.toString(), toolLog.toList(), accumulatedUsage))
    }
}
