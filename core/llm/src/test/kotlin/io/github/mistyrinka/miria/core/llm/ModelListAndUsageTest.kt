package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderType
import io.github.mistyrinka.miria.core.model.TokenUsage
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64

class ModelListAndUsageTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun base() = server.url("/").toString().trimEnd('/')

    @Test
    fun parsesOpenAiAnthropicAndGeminiModelLists() {
        val openAi = ModelListParser.parseOpenAiStyle(
            """{"data":[{"id":"gpt-4o-mini"},{"id":"text-embedding-3-small"},{"id":"gpt-4o"},{"id":"whisper-1"}]}"""
        )
        assertEquals(listOf("gpt-4o", "gpt-4o-mini"), openAi)

        val anthropic = ModelListParser.parseOpenAiStyle(
            """{"data":[{"id":"claude-3-5-sonnet-latest","display_name":"Claude"}],"has_more":false}""",
            filterNonChat = false
        )
        assertEquals(listOf("claude-3-5-sonnet-latest"), anthropic)

        val gemini = ModelListParser.parseGemini(
            """{"models":[
              {"name":"models/gemini-2.0-flash","supportedGenerationMethods":["generateContent"]},
              {"name":"models/text-embedding-004","supportedGenerationMethods":["embedContent"]}
            ],"nextPageToken":"abc"}"""
        )
        assertEquals(listOf("gemini-2.0-flash"), gemini)
        assertEquals("abc", ModelListParser.geminiNextPageToken("""{"models":[],"nextPageToken":"abc"}"""))
    }

    @Test
    fun endpointUrlsAvoidDuplicateVersionSegments() {
        assertEquals(
            "https://api.anthropic.com/v1/models?limit=1000",
            ProviderEndpointUrls.anthropicModelsUrl("https://api.anthropic.com")
        )
        assertEquals(
            "https://gateway.example/v1/models?limit=1000",
            ProviderEndpointUrls.anthropicModelsUrl("https://gateway.example/v1/")
        )
        assertTrue(
            ProviderEndpointUrls.geminiModelsUrl("https://generativelanguage.googleapis.com", "k")
                .startsWith("https://generativelanguage.googleapis.com/v1beta/models?")
        )
    }

    @Test
    fun fetchesModelListsOverHttp() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":[{"id":"gpt-4o"},{"id":"tts-1"}]}"""))
        val openAi = OpenAiCompatibleProvider(
            ProviderConfig("o", "OpenAI", ProviderType.OPENAI_COMPATIBLE, baseUrl = base()),
            "any-format-key"
        ).listModels()
        assertEquals(listOf("gpt-4o"), openAi)
        val openAiReq = server.takeRequest()
        assertEquals("/models", openAiReq.path)
        assertEquals("Bearer any-format-key", openAiReq.getHeader("Authorization"))

        server.enqueue(MockResponse().setBody("""{"data":[{"id":"claude-3-5-haiku-latest"}]}"""))
        val anthropic = AnthropicMessagesProvider(
            ProviderConfig("a", "Anthropic", ProviderType.ANTHROPIC, baseUrl = base()),
            "anthropic-key"
        ).listModels()
        assertEquals(listOf("claude-3-5-haiku-latest"), anthropic)
        val anthropicReq = server.takeRequest()
        assertTrue(anthropicReq.path!!.startsWith("/v1/models"))
        assertEquals("anthropic-key", anthropicReq.getHeader("x-api-key"))
        assertEquals("2023-06-01", anthropicReq.getHeader("anthropic-version"))

        server.enqueue(
            MockResponse().setBody(
                """{"models":[{"name":"models/gemini-2.0-flash","supportedGenerationMethods":["generateContent"]}],"nextPageToken":"p2"}"""
            )
        )
        server.enqueue(
            MockResponse().setBody(
                """{"models":[{"name":"models/gemini-1.5-pro","supportedGenerationMethods":["generateContent"]}]}"""
            )
        )
        val gemini = GeminiProvider(
            ProviderConfig("g", "Gemini", ProviderType.GEMINI, baseUrl = base()),
            "gem-key"
        ).listModels()
        assertEquals(listOf("gemini-1.5-pro", "gemini-2.0-flash"), gemini)
        val g1 = server.takeRequest()
        assertTrue(g1.path!!.contains("/v1beta/models"))
        assertTrue(g1.path!!.contains("key=gem-key"))
        val g2 = server.takeRequest()
        assertTrue(g2.path!!.contains("pageToken=p2"))
    }

    @Test
    fun extractsTokenUsageFromStreams() = runTest {
        val openAiSse = """
            data: {"choices":[{"delta":{"content":"Hi"}}]}

            data: {"choices":[],"usage":{"prompt_tokens":11,"completion_tokens":4,"total_tokens":15}}

            data: [DONE]

        """.trimIndent()
        server.enqueue(MockResponse().setBody(openAiSse).setHeader("Content-Type", "text/event-stream"))
        val openAiEvents = OpenAiCompatibleProvider(
            ProviderConfig("o", "OpenAI", ProviderType.OPENAI_COMPATIBLE, baseUrl = base()),
            "k"
        ).stream(LlmRequest("gpt-4o-mini", "sys", listOf(LlmMessage(MessageRole.USER, "hello")))).toList()
        val openAiUsage = openAiEvents.filterIsInstance<LlmEvent.Finished>().last().usage
        assertEquals(TokenUsage(11, 4, 15, false), openAiUsage)
        val chatReq = server.takeRequest()
        assertTrue(chatReq.body.readUtf8().contains("include_usage"))

        val anthropicSse = """
            event: message_start
            data: {"type":"message_start","message":{"usage":{"input_tokens":21,"output_tokens":1}}}

            event: content_block_delta
            data: {"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"Hello"}}

            event: message_delta
            data: {"type":"message_delta","delta":{"stop_reason":"end_turn"},"usage":{"output_tokens":7}}

            event: message_stop
            data: {"type":"message_stop"}

        """.trimIndent()
        server.enqueue(MockResponse().setBody(anthropicSse).setHeader("Content-Type", "text/event-stream"))
        val anthropicEvents = AnthropicMessagesProvider(
            ProviderConfig("a", "Anthropic", ProviderType.ANTHROPIC, baseUrl = base()),
            "k"
        ).stream(LlmRequest("claude", "sys", listOf(LlmMessage(MessageRole.USER, "hello")))).toList()
        val anthropicUsage = anthropicEvents.filterIsInstance<LlmEvent.Finished>().last().usage
        assertEquals(21, anthropicUsage?.promptTokens)
        assertEquals(7, anthropicUsage?.completionTokens)

        val geminiSse = """
            data: {"candidates":[{"content":{"parts":[{"text":"Hello"}],"role":"model"},"finishReason":"STOP"}],"usageMetadata":{"promptTokenCount":9,"candidatesTokenCount":3,"totalTokenCount":12}}

        """.trimIndent()
        server.enqueue(MockResponse().setBody(geminiSse).setHeader("Content-Type", "text/event-stream"))
        val geminiEvents = GeminiProvider(
            ProviderConfig("g", "Gemini", ProviderType.GEMINI, baseUrl = base()),
            "k"
        ).stream(LlmRequest("gemini", "sys", listOf(LlmMessage(MessageRole.USER, "hello")))).toList()
        val geminiUsage = geminiEvents.filterIsInstance<LlmEvent.Finished>().last().usage
        assertEquals(9, geminiUsage?.promptTokens)
        assertEquals(3, geminiUsage?.completionTokens)
    }

    @Test
    fun openRouterPkceExchangeReturnsKey() = runTest {
        val pkce = OpenRouterOAuth.generatePkce()
        val expected = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(pkce.verifier.toByteArray(Charsets.US_ASCII))
        )
        assertEquals(expected, pkce.challenge)
        assertFalse(pkce.challenge.contains("="))

        val oauth = OpenRouterOAuth(baseUrl = base())
        val url = oauth.authorizationUrl(pkce.challenge)
        assertTrue(url.contains("code_challenge_method=S256"))
        assertTrue(url.contains("callback_url=miria%3A%2F%2Foauth%2Fopenrouter"))
        assertTrue(url.contains("code_challenge=" + pkce.challenge))

        server.enqueue(MockResponse().setBody("""{"key":"sk-or-v1-test"}"""))
        val key = oauth.exchangeCode("auth-code", pkce.verifier)
        assertEquals("sk-or-v1-test", key)
        val req = server.takeRequest()
        assertEquals("/api/v1/auth/keys", req.path)
        assertEquals("POST", req.method)
        val body = req.body.readUtf8()
        assertTrue(body.contains("auth-code"))
        assertTrue(body.contains(pkce.verifier))
        assertTrue(body.contains("S256"))
    }
}
