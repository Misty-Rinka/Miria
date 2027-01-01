package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.LlmError
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.ModelCapabilities
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit

interface LlmProvider {
    val id: String
    val capabilities: ModelCapabilities
    fun stream(request: LlmRequest): Flow<LlmEvent>
    suspend fun testConnection(): ConnectionTestResult

    /** Lists model ids exposed by the provider's models endpoint. Throws on HTTP/network failure. */
    suspend fun listModels(): List<String> = emptyList()
}

internal val MiriaJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

internal fun mapHttpError(code: Int, body: String): LlmError {
    val trimmed = body.take(260).ifBlank { "HTTP $code" }
    return when {
        code == 401 || code == 403 -> LlmError.Auth("Authentication failed ($code): $trimmed", code)
        code == 429 -> LlmError.RateLimited("Rate limited (429): $trimmed")
        code in 500..599 -> LlmError.Server("Server error ($code): $trimmed", code)
        else -> LlmError.InvalidRequest("Request error ($code): $trimmed", code)
    }
}

/**
 * Retries transient errors (429, 5xx, network IO) with exponential backoff ONLY before
 * any output delta has been emitted.
 */
fun LlmProvider.streamWithRetry(
    request: LlmRequest,
    maxAttempts: Int = 3,
    initialDelayMs: Long = 600L
): Flow<LlmEvent> = flow {
    var attempt = 0
    while (attempt < maxAttempts) {
        attempt++
        var emittedContent = false
        var retryableFailure: LlmError? = null

        stream(request).collect { event ->
            when (event) {
                is LlmEvent.TextDelta,
                is LlmEvent.ReasoningDelta,
                is LlmEvent.ToolCallStarted -> {
                    emittedContent = true
                    emit(event)
                }
                is LlmEvent.Failed -> {
                    val isRetryable = !emittedContent && (
                        event.error is LlmError.RateLimited ||
                            event.error is LlmError.Server ||
                            event.error is LlmError.Network
                        )
                    if (isRetryable && attempt < maxAttempts) {
                        retryableFailure = event.error
                    } else {
                        emit(event)
                    }
                }
                else -> emit(event)
            }
        }

        if (retryableFailure == null) return@flow
        delay(initialDelayMs * (1L shl (attempt - 1)))
    }
}

internal suspend fun executeWithIoGuard(block: suspend () -> ConnectionTestResult): ConnectionTestResult {
    return try {
        block()
    } catch (e: IOException) {
        ConnectionTestResult(success = false, message = e.message ?: "Network error")
    } catch (e: Exception) {
        ConnectionTestResult(success = false, message = e.message ?: "Unexpected error")
    }
}
