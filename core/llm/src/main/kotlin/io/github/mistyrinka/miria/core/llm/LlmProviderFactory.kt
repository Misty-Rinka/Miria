package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderType
import okhttp3.OkHttpClient

object LlmProviderFactory {
    fun create(
        config: ProviderConfig,
        apiKey: String,
        client: OkHttpClient = defaultOkHttpClient()
    ): LlmProvider = when (config.type) {
        ProviderType.OPENAI_COMPATIBLE -> OpenAiCompatibleProvider(config, apiKey, client)
        ProviderType.ANTHROPIC -> AnthropicMessagesProvider(config, apiKey, client)
        ProviderType.GEMINI -> GeminiProvider(config, apiKey, client)
    }

    suspend fun embedText(
        config: ProviderConfig,
        apiKey: String,
        text: String,
        client: OkHttpClient = defaultOkHttpClient()
    ): List<Float>? = when (config.type) {
        ProviderType.OPENAI_COMPATIBLE -> OpenAiCompatibleProvider(config, apiKey, client).embed(text)
        ProviderType.GEMINI -> GeminiProvider(config, apiKey, client).embed(text)
        ProviderType.ANTHROPIC -> null
    }
}
