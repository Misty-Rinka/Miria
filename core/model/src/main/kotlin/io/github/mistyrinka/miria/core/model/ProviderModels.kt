package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProviderType(
    val defaultBaseUrl: String,
    val defaultModel: String,
    val defaultEmbeddingModel: String
) {
    OPENAI_COMPATIBLE(
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        defaultEmbeddingModel = "text-embedding-3-small"
    ),
    ANTHROPIC(
        defaultBaseUrl = "https://api.anthropic.com",
        defaultModel = "claude-3-5-sonnet-latest",
        defaultEmbeddingModel = ""
    ),
    GEMINI(
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultModel = "gemini-2.0-flash",
        defaultEmbeddingModel = "text-embedding-004"
    )
}

/**
 * Non-secret provider metadata persisted in DataStore.
 * The API key itself is stored separately in Android Keystore-backed encrypted storage.
 */
@Serializable
data class ProviderConfig(
    val id: String,
    val displayName: String,
    val type: ProviderType,
    val baseUrl: String = type.defaultBaseUrl,
    val modelName: String = type.defaultModel,
    val embeddingModel: String = type.defaultEmbeddingModel,
    val temperature: Double = 0.7,
    /** Optional custom billing / usage dashboard URL; blank = use the preset for this endpoint. */
    val billingUrl: String = ""
)

@Serializable
enum class MemoryStorageMode {
    ON_DEVICE,
    CLOUD_EMBEDDING
}

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L
)
