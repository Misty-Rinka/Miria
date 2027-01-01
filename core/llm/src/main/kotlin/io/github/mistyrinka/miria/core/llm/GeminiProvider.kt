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

class GeminiProvider(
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

    private fun normalizeGeminiTurns(messages: List<LlmMessage>): List<LlmMessage> {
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
        return out
    }

    internal fun buildRequestBody(request: LlmRequest): String {
        val body = buildJsonObject {
            if (request.systemPrompt.isNotBlank()) {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", request.systemPrompt) })
                    })
                })
            }
            val normalizedMessages = normalizeGeminiTurns(request.messages)
            put("contents", buildJsonArray {
                for (msg in normalizedMessages) {
                    when (msg.role) {
                        MessageRole.SYSTEM -> Unit
                        MessageRole.USER -> {
                            add(buildJsonObject {
                                put("role", "user")
                                put("parts", buildJsonArray {
                                    add(buildJsonObject { put("text", msg.content) })
                                })
                            })
                        }
                        MessageRole.ASSISTANT -> {
                            add(buildJsonObject {
                                put("role", "model")
                                put("parts", buildJsonArray {
                                    if (msg.content.isNotBlank()) {
                                        add(buildJsonObject { put("text", msg.content) })
                                    }
                                    for (tc in msg.toolCalls) {
                                        val argsObj = try {
                                            MiriaJson.parseToJsonElement(tc.argumentsJson).jsonObject
                                        } catch (_: Exception) {
                                            buildJsonObject {}
                                        }
                                        add(buildJsonObject {
                                            put("functionCall", buildJsonObject {
                                                put("name", tc.name)
                                                put("args", argsObj)
                                            })
                                        })
                                    }
                                })
                            })
                        }
                        MessageRole.TOOL -> {
                            add(buildJsonObject {
                                put("role", "user")
                                put("parts", buildJsonArray {
                                    add(buildJsonObject {
                                        put("functionResponse", buildJsonObject {
                                            put("name", msg.toolName ?: "tool")
                                            put("response", buildJsonObject {
                                                put("result", msg.content)
                                            })
                                        })
                                    })
                                })
                            })
                        }
                    }
                }
            })
            if (request.tools.isNotEmpty()) {
                put("tools", buildJsonArray {
                    add(buildJsonObject {
                        put("functionDeclarations", buildJsonArray {
                            for (tool in request.tools) {
                                val schemaObj = try {
                                    MiriaJson.parseToJsonElement(tool.parametersJsonSchema).jsonObject
                                } catch (_: Exception) {
                                    buildJsonObject { put("type", "object") }
                                }
                                add(buildJsonObject {
                                    put("name", tool.name)
                                    put("description", tool.description)
                                    put("parameters", schemaObj)
                                })
                            }
                        })
                    })
                })
            }
            put("generationConfig", buildJsonObject {
                put("temperature", request.temperature)
                put("maxOutputTokens", request.maxTokens)
            })
        }
        return body.toString()
    }

    override fun stream(request: LlmRequest): Flow<LlmEvent> = callbackFlow {
        val model = request.model.ifBlank { config.modelName }
        val url = "${normalizedBaseUrl()}/v1beta/models/$model:streamGenerateContent?alt=sse&key=$apiKey"
        val httpReq = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream")
            .post(buildRequestBody(request).toRequestBody("application/json; charset=utf-8".toMediaType()))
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

                    var toolIdx = 0
                    var sawToolCall = false
                    var usage: TokenUsage? = null

                    try {
                        SseParser.parse(body.charStream().buffered()) { frame ->
                            val obj = try {
                                MiriaJson.parseToJsonElement(frame.data).jsonObject
                            } catch (_: Exception) {
                                return@parse
                            }
                            (obj["usageMetadata"] as? JsonObject)?.let { u ->
                                usage = TokenUsage(
                                    promptTokens = u["promptTokenCount"]?.jsonPrimitive?.intOrNull ?: 0,
                                    completionTokens = u["candidatesTokenCount"]?.jsonPrimitive?.intOrNull ?: 0
                                )
                            }
                            val candidates = obj["candidates"] as? JsonArray ?: return@parse
                            val first = candidates.firstOrNull() as? JsonObject ?: return@parse
                            val parts = ((first["content"] as? JsonObject)?.get("parts") as? JsonArray) ?: return@parse
                            for (partEl in parts) {
                                val part = partEl as? JsonObject ?: continue
                                part["text"]?.jsonPrimitive?.contentOrNull?.let { txt ->
                                    if (txt.isNotEmpty()) trySend(LlmEvent.TextDelta(txt))
                                }
                                (part["functionCall"] as? JsonObject)?.let { fc ->
                                    val name = fc["name"]?.jsonPrimitive?.contentOrNull ?: return@let
                                    val args = fc["args"]?.toString() ?: "{}"
                                    val idx = toolIdx++
                                    sawToolCall = true
                                    trySend(LlmEvent.ToolCallStarted(idx, "gemini_call_$idx", name))
                                    trySend(LlmEvent.ToolCallArgsDelta(idx, args))
                                    trySend(LlmEvent.ToolCallFinished(idx))
                                }
                            }
                        }
                        trySend(
                            LlmEvent.Finished(
                                reason = if (sawToolCall) StopReason.TOOL_USE else StopReason.END_TURN,
                                usage = usage
                            )
                        )
                    } catch (e: Exception) {
                        if (!call.isCanceled()) {
                            trySend(LlmEvent.Failed(LlmError.Parse(e.message ?: "Gemini parse error")))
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
        val collected = linkedSetOf<String>()
        var pageToken: String? = null
        var pages = 0
        do {
            val req = Request.Builder()
                .url(ProviderEndpointUrls.geminiModelsUrl(config.baseUrl, apiKey, pageToken))
                .get()
                .build()
            val body = client.newCall(req).execute().use { resp ->
                val b = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${b.take(160)}")
                b
            }
            collected += ModelListParser.parseGemini(body)
            pageToken = ModelListParser.geminiNextPageToken(body)
            pages++
        } while (pageToken != null && pages < 10)
        collected.sorted()
    }

    override suspend fun testConnection(): ConnectionTestResult = withContext(Dispatchers.IO) {
        executeWithIoGuard {
            val start = System.currentTimeMillis()
            val url = "${normalizedBaseUrl()}/v1beta/models?key=$apiKey"
            val req = Request.Builder().url(url).get().build()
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

    suspend fun embed(text: String): List<Float>? = withContext(Dispatchers.IO) {
        val model = config.embeddingModel.ifBlank { "text-embedding-004" }
        val payload = buildJsonObject {
            put("content", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", text) })
                })
            })
        }.toString()
        val req = Request.Builder()
            .url("${normalizedBaseUrl()}/v1beta/models/$model:embedContent?key=$apiKey")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val json = MiriaJson.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val values = json["embedding"]?.jsonObject?.get("values")?.jsonArray ?: return@withContext null
                values.mapNotNull { (it as? JsonPrimitive)?.doubleOrNull?.toFloat() }
            }
        } catch (_: Exception) {
            null
        }
    }
}
