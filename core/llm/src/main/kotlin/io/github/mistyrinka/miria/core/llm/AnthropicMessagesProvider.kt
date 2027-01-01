package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.LlmError
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ModelCapabilities
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.StopReason
import io.github.mistyrinka.miria.core.model.TokenUsage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException

class AnthropicMessagesProvider(
    private val config: ProviderConfig,
    private val apiKey: String,
    private val client: OkHttpClient = defaultOkHttpClient()
) : LlmProvider {

    override val id: String = config.id
    override val capabilities: ModelCapabilities = ModelCapabilities(
        supportsTools = true,
        supportsVision = true,
        supportsReasoning = true
    )

    private fun normalizedBaseUrl(): String = config.baseUrl.trimEnd('/')

    private fun normalizeAlternatingTurns(messages: List<LlmMessage>): List<LlmMessage> {
        val out = mutableListOf<LlmMessage>()
        for (m in messages) {
            if (m.role == MessageRole.SYSTEM) continue
            if (m.content.isBlank() && m.toolCalls.isEmpty()) continue
            val prev = out.lastOrNull()
            if (prev != null && prev.role == m.role && prev.toolCalls.isEmpty() && m.toolCalls.isEmpty() && m.role != MessageRole.TOOL) {
                out[out.lastIndex] = prev.copy(content = prev.content + "\n\n" + m.content)
            } else {
                out += m
            }
        }
        if (out.isNotEmpty() && out.first().role == MessageRole.ASSISTANT) {
            out.add(0, LlmMessage(MessageRole.USER, "[Conversation resumed]"))
        }
        return out
    }

    internal fun buildRequestBody(request: LlmRequest, stream: Boolean = true): String {
        val body = buildJsonObject {
            put("model", request.model.ifBlank { config.modelName })
            put("max_tokens", request.maxTokens)
            put("stream", stream)
            put("temperature", request.temperature)
            if (request.systemPrompt.isNotBlank()) {
                put("system", request.systemPrompt)
            }
            val normalizedMessages = normalizeAlternatingTurns(request.messages)
            put("messages", buildJsonArray {
                for (msg in normalizedMessages) {
                    when (msg.role) {
                        MessageRole.SYSTEM -> Unit
                        MessageRole.USER -> {
                            add(buildJsonObject {
                                put("role", "user")
                                put("content", msg.content)
                            })
                        }
                        MessageRole.ASSISTANT -> {
                            if (msg.toolCalls.isEmpty()) {
                                add(buildJsonObject {
                                    put("role", "assistant")
                                    put("content", msg.content)
                                })
                            } else {
                                add(buildJsonObject {
                                    put("role", "assistant")
                                    put("content", buildJsonArray {
                                        if (msg.content.isNotBlank()) {
                                            add(buildJsonObject {
                                                put("type", "text")
                                                put("text", msg.content)
                                            })
                                        }
                                        for (tc in msg.toolCalls) {
                                            val inputObj = try {
                                                MiriaJson.parseToJsonElement(tc.argumentsJson).jsonObject
                                            } catch (_: Exception) {
                                                buildJsonObject {}
                                            }
                                            add(buildJsonObject {
                                                put("type", "tool_use")
                                                put("id", tc.id)
                                                put("name", tc.name)
                                                put("input", inputObj)
                                            })
                                        }
                                    })
                                })
                            }
                        }
                        MessageRole.TOOL -> {
                            add(buildJsonObject {
                                put("role", "user")
                                put("content", buildJsonArray {
                                    add(buildJsonObject {
                                        put("type", "tool_result")
                                        put("tool_use_id", msg.toolCallId ?: "")
                                        put("content", msg.content)
                                    })
                                })
                            })
                        }
                    }
                }
            })
            if (request.tools.isNotEmpty()) {
                put("tools", buildJsonArray {
                    for (tool in request.tools) {
                        val schemaObj = try {
                            MiriaJson.parseToJsonElement(tool.parametersJsonSchema).jsonObject
                        } catch (_: Exception) {
                            buildJsonObject { put("type", "object") }
                        }
                        add(buildJsonObject {
                            put("name", tool.name)
                            put("description", tool.description)
                            put("input_schema", schemaObj)
                        })
                    }
                })
            }
        }
        return body.toString()
    }

    override fun stream(request: LlmRequest): Flow<LlmEvent> = callbackFlow {
        val url = "${normalizedBaseUrl()}/v1/messages"
        val httpReq = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(buildRequestBody(request, stream = true).toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val call = client.newCall(httpReq)
        trySend(LlmEvent.Started)

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!call.isCanceled()) {
                    trySend(LlmEvent.Failed(LlmError.Network(e.message ?: "Network error")))
                }
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    if (!resp.isSuccessful) {
                        trySend(LlmEvent.Failed(mapHttpError(resp.code, resp.body?.string().orEmpty())))
                        close()
                        return
                    }
                    val body = resp.body
                    if (body == null) {
                        trySend(LlmEvent.Failed(LlmError.Parse("Empty response body")))
                        close()
                        return
                    }

                    val activeToolBlockIndices = mutableSetOf<Int>()
                    var stopReason = StopReason.END_TURN
                    var inputTokens = 0
                    var outputTokens = 0
                    var emittedFinish = false

                    try {
                        SseParser.parse(body.charStream().buffered()) { frame ->
                            val obj = try {
                                MiriaJson.parseToJsonElement(frame.data).jsonObject
                            } catch (_: Exception) {
                                return@parse
                            }
                            val type = obj["type"]?.jsonPrimitive?.contentOrNull ?: frame.event
                            when (type) {
                                "message_start" -> {
                                    val u = (obj["message"] as? JsonObject)?.get("usage") as? JsonObject
                                    inputTokens = u?.get("input_tokens")?.jsonPrimitive?.intOrNull ?: inputTokens
                                }
                                "content_block_start" -> {
                                    val index = obj["index"]?.jsonPrimitive?.intOrNull ?: 0
                                    val block = obj["content_block"] as? JsonObject
                                    if (block?.get("type")?.jsonPrimitive?.contentOrNull == "tool_use") {
                                        val id = block["id"]?.jsonPrimitive?.contentOrNull ?: "tool_$index"
                                        val name = block["name"]?.jsonPrimitive?.contentOrNull ?: ""
                                        activeToolBlockIndices.add(index)
                                        trySend(LlmEvent.ToolCallStarted(index, id, name))
                                    }
                                }
                                "content_block_delta" -> {
                                    val index = obj["index"]?.jsonPrimitive?.intOrNull ?: 0
                                    val delta = obj["delta"] as? JsonObject ?: return@parse
                                    when (delta["type"]?.jsonPrimitive?.contentOrNull) {
                                        "text_delta" -> {
                                            delta["text"]?.jsonPrimitive?.contentOrNull?.let { t ->
                                                if (t.isNotEmpty()) trySend(LlmEvent.TextDelta(t))
                                            }
                                        }
                                        "thinking_delta" -> {
                                            delta["thinking"]?.jsonPrimitive?.contentOrNull?.let { t ->
                                                if (t.isNotEmpty()) trySend(LlmEvent.ReasoningDelta(t))
                                            }
                                        }
                                        "input_json_delta" -> {
                                            delta["partial_json"]?.jsonPrimitive?.contentOrNull?.let { j ->
                                                if (j.isNotEmpty()) trySend(LlmEvent.ToolCallArgsDelta(index, j))
                                            }
                                        }
                                    }
                                }
                                "content_block_stop" -> {
                                    val index = obj["index"]?.jsonPrimitive?.intOrNull ?: 0
                                    if (activeToolBlockIndices.remove(index)) {
                                        trySend(LlmEvent.ToolCallFinished(index))
                                    }
                                }
                                "message_delta" -> {
                                    val delta = obj["delta"] as? JsonObject
                                    when (delta?.get("stop_reason")?.jsonPrimitive?.contentOrNull) {
                                        "tool_use" -> stopReason = StopReason.TOOL_USE
                                        "max_tokens" -> stopReason = StopReason.MAX_TOKENS
                                        "end_turn" -> stopReason = StopReason.END_TURN
                                    }
                                    val u = obj["usage"] as? JsonObject
                                    outputTokens = u?.get("output_tokens")?.jsonPrimitive?.intOrNull ?: outputTokens
                                }
                                "message_stop" -> {
                                    if (!emittedFinish) {
                                        emittedFinish = true
                                        trySend(LlmEvent.Finished(stopReason, TokenUsage(inputTokens, outputTokens)))
                                    }
                                }
                                "error" -> {
                                    val msg = (obj["error"] as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
                                        ?: "Anthropic stream error"
                                    emittedFinish = true
                                    trySend(LlmEvent.Failed(LlmError.Server(msg)))
                                }
                            }
                        }
                        if (!emittedFinish) {
                            trySend(LlmEvent.Finished(stopReason, TokenUsage(inputTokens, outputTokens)))
                        }
                    } catch (e: Exception) {
                        if (!call.isCanceled()) {
                            trySend(LlmEvent.Failed(LlmError.Parse(e.message ?: "Anthropic parse error")))
                        }
                    } finally {
                        close()
                    }
                }
            }
        })

        awaitClose { call.cancel() }
    }.flowOn(Dispatchers.IO)

    override suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(ProviderEndpointUrls.anthropicModelsUrl(config.baseUrl))
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .get()
            .build()
        var code = 0
        val body = client.newCall(req).execute().use { resp ->
            code = resp.code
            val b = resp.body?.string().orEmpty()
            if (!resp.isSuccessful && resp.code != 404) throw IOException("HTTP ${resp.code}: ${b.take(160)}")
            if (resp.isSuccessful) b else null
        }
        if (body != null) return@withContext ModelListParser.parseOpenAiStyle(body, filterNonChat = false)
        // Some Anthropic-compatible gateways only expose an OpenAI-style /models path; retry there on 404.
        val fallback = Request.Builder()
            .url(ProviderEndpointUrls.openAiModelsUrl(config.baseUrl))
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .get()
            .build()
        client.newCall(fallback).execute().use { resp ->
            val b = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("HTTP $code / ${resp.code}: ${b.take(160)}")
            ModelListParser.parseOpenAiStyle(b, filterNonChat = false)
        }
    }

    override suspend fun testConnection(): ConnectionTestResult = withContext(Dispatchers.IO) {
        executeWithIoGuard {
            val start = System.currentTimeMillis()
            val req = Request.Builder()
                .url("${normalizedBaseUrl()}/v1/models")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.isSuccessful) {
                    ConnectionTestResult(true, "Connected (${resp.code})", elapsed)
                } else {
                    ConnectionTestResult(false, "HTTP ${resp.code}: ${resp.body?.string().orEmpty().take(160)}", elapsed)
                }
            }
        }
    }
}
