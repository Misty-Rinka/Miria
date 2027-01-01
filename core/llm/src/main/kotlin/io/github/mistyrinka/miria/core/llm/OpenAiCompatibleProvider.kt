package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.LlmError
import io.github.mistyrinka.miria.core.model.LlmEvent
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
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

class OpenAiCompatibleProvider(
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

    internal fun buildChatRequestBody(request: LlmRequest, stream: Boolean = true): String {
        val body = buildJsonObject {
            put("model", request.model.ifBlank { config.modelName })
            put("stream", stream)
            if (stream) {
                put("stream_options", buildJsonObject { put("include_usage", true) })
            }
            put("temperature", request.temperature)
            put("max_tokens", request.maxTokens)
            put("messages", buildJsonArray {
                if (request.systemPrompt.isNotBlank()) {
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", request.systemPrompt)
                    })
                }
                for (msg in request.messages) {
                    add(buildJsonObject {
                        put("role", when (msg.role) {
                            MessageRole.SYSTEM -> "system"
                            MessageRole.USER -> "user"
                            MessageRole.ASSISTANT -> "assistant"
                            MessageRole.TOOL -> "tool"
                        })
                        if (msg.content.isNotEmpty() || msg.toolCalls.isEmpty()) {
                            put("content", msg.content)
                        }
                        if (msg.role == MessageRole.TOOL && msg.toolCallId != null) {
                            put("tool_call_id", msg.toolCallId)
                        }
                        if (msg.toolCalls.isNotEmpty()) {
                            put("tool_calls", buildJsonArray {
                                for (tc in msg.toolCalls) {
                                    add(buildJsonObject {
                                        put("id", tc.id)
                                        put("type", "function")
                                        put("function", buildJsonObject {
                                            put("name", tc.name)
                                            put("arguments", tc.argumentsJson)
                                        })
                                    })
                                }
                            })
                        }
                    })
                }
            })
            if (request.tools.isNotEmpty()) {
                put("tools", buildJsonArray {
                    for (tool in request.tools) {
                        val paramsObj = try {
                            MiriaJson.parseToJsonElement(tool.parametersJsonSchema).jsonObject
                        } catch (_: Exception) {
                            buildJsonObject { put("type", "object") }
                        }
                        add(buildJsonObject {
                            put("type", "function")
                            put("function", buildJsonObject {
                                put("name", tool.name)
                                put("description", tool.description)
                                put("parameters", paramsObj)
                            })
                        })
                    }
                })
            }
        }
        return body.toString()
    }

    override fun stream(request: LlmRequest): Flow<LlmEvent> = callbackFlow {
        val url = "${normalizedBaseUrl()}/chat/completions"
        val jsonBody = buildChatRequestBody(request, stream = true)
        val httpReq = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream")
            .apply {
                if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey")
            }
            .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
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
                        val errBody = resp.body?.string().orEmpty()
                        trySend(LlmEvent.Failed(mapHttpError(resp.code, errBody)))
                        close()
                        return
                    }
                    val body = resp.body
                    if (body == null) {
                        trySend(LlmEvent.Failed(LlmError.Parse("Empty response body")))
                        close()
                        return
                    }

                    val startedToolIndices = mutableSetOf<Int>()
                    var stopReason = StopReason.END_TURN
                    var usage: TokenUsage? = null
                    var emittedFinish = false

                    try {
                        SseParser.parse(body.charStream().buffered()) { frame ->
                            val payload = frame.data.trim()
                            if (payload == "[DONE]") {
                                for (idx in startedToolIndices) {
                                    trySend(LlmEvent.ToolCallFinished(idx))
                                }
                                startedToolIndices.clear()
                                if (!emittedFinish) {
                                    emittedFinish = true
                                    trySend(LlmEvent.Finished(stopReason, usage))
                                }
                                return@parse
                            }
                            if (payload.isEmpty()) return@parse

                            val rootObj = try {
                                MiriaJson.parseToJsonElement(payload).jsonObject
                            } catch (e: Exception) {
                                return@parse
                            }

                            rootObj["error"]?.let { errEl ->
                                val msg = (errEl as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
                                    ?: errEl.toString()
                                trySend(LlmEvent.Failed(LlmError.Server(msg)))
                                emittedFinish = true
                                return@parse
                            }

                            rootObj["usage"]?.let { uEl ->
                                val uObj = uEl as? JsonObject
                                if (uObj != null) {
                                    usage = TokenUsage(
                                        promptTokens = uObj["prompt_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                                        completionTokens = uObj["completion_tokens"]?.jsonPrimitive?.intOrNull ?: 0
                                    )
                                }
                            }

                            val choices = rootObj["choices"] as? JsonArray ?: return@parse
                            val first = choices.firstOrNull() as? JsonObject ?: return@parse
                            val delta = first["delta"] as? JsonObject

                            delta?.get("reasoning_content")?.jsonPrimitive?.contentOrNull?.let { r ->
                                if (r.isNotEmpty()) trySend(LlmEvent.ReasoningDelta(r))
                            }
                            delta?.get("content")?.jsonPrimitive?.contentOrNull?.let { c ->
                                if (c.isNotEmpty()) trySend(LlmEvent.TextDelta(c))
                            }
                            (delta?.get("tool_calls") as? JsonArray)?.forEach { tcEl ->
                                val tcObj = tcEl as? JsonObject ?: return@forEach
                                val index = tcObj["index"]?.jsonPrimitive?.intOrNull ?: 0
                                val fn = tcObj["function"] as? JsonObject
                                if (index !in startedToolIndices) {
                                    val tcId = tcObj["id"]?.jsonPrimitive?.contentOrNull ?: "call_$index"
                                    val name = fn?.get("name")?.jsonPrimitive?.contentOrNull ?: ""
                                    if (name.isNotEmpty() || tcObj["id"] != null) {
                                        startedToolIndices.add(index)
                                        trySend(LlmEvent.ToolCallStarted(index, tcId, name))
                                    }
                                }
                                fn?.get("arguments")?.jsonPrimitive?.contentOrNull?.let { argDelta ->
                                    if (argDelta.isNotEmpty()) {
                                        trySend(LlmEvent.ToolCallArgsDelta(index, argDelta))
                                    }
                                }
                            }

                            first["finish_reason"]?.jsonPrimitive?.contentOrNull?.let { fr ->
                                stopReason = when (fr) {
                                    "tool_calls" -> StopReason.TOOL_USE
                                    "length" -> StopReason.MAX_TOKENS
                                    "stop" -> StopReason.END_TURN
                                    else -> StopReason.UNKNOWN
                                }
                            }
                        }

                        if (!emittedFinish) {
                            for (idx in startedToolIndices) {
                                trySend(LlmEvent.ToolCallFinished(idx))
                            }
                            trySend(LlmEvent.Finished(stopReason, usage))
                        }
                    } catch (e: Exception) {
                        if (!call.isCanceled()) {
                            trySend(LlmEvent.Failed(LlmError.Parse(e.message ?: "Stream parse error")))
                        }
                    } finally {
                        close()
                    }
                }
            }
        })

        awaitClose { call.cancel() }
    }.flowOn(Dispatchers.IO)

    override suspend fun testConnection(): ConnectionTestResult = withContext(Dispatchers.IO) {
        executeWithIoGuard {
            val start = System.currentTimeMillis()
            val url = "${normalizedBaseUrl()}/models"
            val req = Request.Builder()
                .url(url)
                .apply {
                    if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey")
                }
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.isSuccessful) {
                    ConnectionTestResult(true, "Connected (${resp.code})", elapsed)
                } else {
                    val body = resp.body?.string().orEmpty().take(160)
                    ConnectionTestResult(false, "HTTP ${resp.code}: $body", elapsed)
                }
            }
        }
    }

    override suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${normalizedBaseUrl()}/models")
            .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${body.take(160)}")
            ModelListParser.parseOpenAiStyle(body)
        }
    }

    /**
     * Fetches a cloud embedding vector via the OpenAI-compatible /embeddings endpoint.
     */
    suspend fun embed(text: String): List<Float>? = withContext(Dispatchers.IO) {
        val model = config.embeddingModel.ifBlank { "text-embedding-3-small" }
        val payload = buildJsonObject {
            put("model", model)
            put("input", text)
        }.toString()
        val req = Request.Builder()
            .url("${normalizedBaseUrl()}/embeddings")
            .apply {
                if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey")
            }
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val json = MiriaJson.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val vec = json["data"]?.jsonArray?.firstOrNull()?.jsonObject?.get("embedding")?.jsonArray
                    ?: return@withContext null
                vec.mapNotNull { (it as? JsonPrimitive)?.doubleOrNull?.toFloat() }
            }
        } catch (_: Exception) {
            null
        }
    }
}
