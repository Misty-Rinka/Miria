package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderType
import io.github.mistyrinka.miria.core.model.StopReason
import io.github.mistyrinka.miria.core.model.ToolDefinition
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProviderAdaptersTest {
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

    @Test
    fun openAiStreamsTextAndToolCallsAndVerifiesRequest() = runTest {
        val sse = """
            data: {"choices":[{"delta":{"content":"Let me "}}]}

            data: {"choices":[{"delta":{"content":"check."}}]}

            data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"call_1","type":"function","function":{"name":"get_time","arguments":""}}]}}]}

            data: {"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"arguments":"{}"}}]}}]}

            data: {"choices":[{"delta":{},"finish_reason":"tool_calls"}],"usage":{"prompt_tokens":12,"completion_tokens":8}}

            data: [DONE]

        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(sse))

        val cfg = ProviderConfig(
            id = "p_openai",
            displayName = "OpenAI",
            type = ProviderType.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            modelName = "gpt-4o-mini"
        )
        val provider = OpenAiCompatibleProvider(cfg, apiKey = "sk-test-123")
        val req = LlmRequest(
            model = "gpt-4o-mini",
            systemPrompt = "You are Miria.",
            messages = listOf(LlmMessage(MessageRole.USER, "What time is it?")),
            tools = listOf(ToolDefinition("get_time", "Get current time", """{"type":"object","properties":{}}"""))
        )

        val events = provider.stream(req).toList()
        val recorded = server.takeRequest()
        assertEquals("Bearer sk-test-123", recorded.getHeader("Authorization"))
        assertTrue(recorded.path!!.endsWith("/v1/chat/completions"))
        val reqBody = recorded.body.readUtf8()
        assertTrue(reqBody.contains("gpt-4o-mini"))
        assertTrue(reqBody.contains("get_time"))

        val text = events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Let me check.", text)
        val tcStart = events.filterIsInstance<LlmEvent.ToolCallStarted>().single()
        assertEquals("call_1", tcStart.id)
        assertEquals("get_time", tcStart.name)
        val args = events.filterIsInstance<LlmEvent.ToolCallArgsDelta>().joinToString("") { it.delta }
        assertEquals("{}", args)
        val finished = events.filterIsInstance<LlmEvent.Finished>().single()
        assertEquals(StopReason.TOOL_USE, finished.reason)
    }

    @Test
    fun openAiTestConnectionAndEmbeddingsWork() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":[{"id":"gpt-4o-mini"}]}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":[{"embedding":[0.1,0.2,0.3]}]}"""))

        val cfg = ProviderConfig(
            id = "p_openai",
            displayName = "OpenAI",
            type = ProviderType.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            modelName = "gpt-4o-mini"
        )
        val provider = OpenAiCompatibleProvider(cfg, apiKey = "sk-test")
        val conn = provider.testConnection()
        assertTrue(conn.success)

        val vec = provider.embed("hello miria")
        assertEquals(listOf(0.1f, 0.2f, 0.3f), vec)
    }

    @Test
    fun anthropicStreamsTextAndToolUseDelta() = runTest {
        val sse = """
            event: message_start
            data: {"type":"message_start","message":{"usage":{"input_tokens":15}}}

            event: content_block_delta
            data: {"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"Hello "}}

            event: content_block_delta
            data: {"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"James!"}}

            event: content_block_start
            data: {"type":"content_block_start","index":1,"content_block":{"type":"tool_use","id":"toolu_1","name":"remember_fact"}}

            event: content_block_delta
            data: {"type":"content_block_delta","index":1,"delta":{"type":"input_json_delta","partial_json":"{"fact":"Likes tea"}"}}

            event: content_block_stop
            data: {"type":"content_block_stop","index":1}

            event: message_delta
            data: {"type":"message_delta","delta":{"stop_reason":"tool_use"},"usage":{"output_tokens":9}}

            event: message_stop
            data: {"type":"message_stop"}

        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(sse))

        val cfg = ProviderConfig(
            id = "p_anth",
            displayName = "Anthropic",
            type = ProviderType.ANTHROPIC,
            baseUrl = server.url("/").toString().trimEnd('/'),
            modelName = "claude-3-5-sonnet-latest"
        )
        val provider = AnthropicMessagesProvider(cfg, apiKey = "sk-ant-123")
        val events = provider.stream(
            LlmRequest(
                model = cfg.modelName,
                systemPrompt = "System",
                messages = listOf(LlmMessage(MessageRole.USER, "Hi"))
            )
        ).toList()

        val recorded = server.takeRequest()
        assertEquals("sk-ant-123", recorded.getHeader("x-api-key"))
        assertEquals("2023-06-01", recorded.getHeader("anthropic-version"))

        val text = events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Hello James!", text)
        val tc = events.filterIsInstance<LlmEvent.ToolCallStarted>().single()
        assertEquals("remember_fact", tc.name)
        val finished = events.filterIsInstance<LlmEvent.Finished>().single()
        assertEquals(StopReason.TOOL_USE, finished.reason)
        assertEquals(15, finished.usage?.promptTokens)
        assertEquals(9, finished.usage?.completionTokens)
    }

    @Test
    fun geminiStreamsTextAndFunctionCall() = runTest {
        val sse = """
            data: {"candidates":[{"content":{"parts":[{"text":"Checking "}]}}]}

            data: {"candidates":[{"content":{"parts":[{"functionCall":{"name":"get_time","args":{}}}]}}],"usageMetadata":{"promptTokenCount":10,"candidatesTokenCount":5}}

        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(sse))

        val cfg = ProviderConfig(
            id = "p_gem",
            displayName = "Gemini",
            type = ProviderType.GEMINI,
            baseUrl = server.url("/").toString().trimEnd('/'),
            modelName = "gemini-2.0-flash"
        )
        val provider = GeminiProvider(cfg, apiKey = "gem-key")
        val events = provider.stream(
            LlmRequest(
                model = cfg.modelName,
                messages = listOf(LlmMessage(MessageRole.USER, "Time?"))
            )
        ).toList()

        val recorded = server.takeRequest()
        assertTrue(recorded.path!!.contains("streamGenerateContent?alt=sse&key=gem-key"))
        val text = events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Checking ", text)
        val tc = events.filterIsInstance<LlmEvent.ToolCallStarted>().single()
        assertEquals("get_time", tc.name)
        assertEquals(StopReason.TOOL_USE, events.filterIsInstance<LlmEvent.Finished>().single().reason)
    }

    @Test
    fun retryPolicyRetries429BeforeFirstDelta() = runTest {
        server.enqueue(MockResponse().setResponseCode(429).setBody("rate limit"))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                data: {"choices":[{"delta":{"content":"Recovered"}}]}

                data: [DONE]

                """.trimIndent()
            )
        )

        val cfg = ProviderConfig(
            id = "p_retry",
            displayName = "Retry",
            type = ProviderType.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            modelName = "gpt-4o-mini"
        )
        val provider = OpenAiCompatibleProvider(cfg, apiKey = "sk-test")
        val events = provider.streamWithRetry(
            LlmRequest(model = "gpt-4o-mini", messages = listOf(LlmMessage(MessageRole.USER, "Hi"))),
            maxAttempts = 2,
            initialDelayMs = 10L
        ).toList()

        val text = events.filterIsInstance<LlmEvent.TextDelta>().joinToString("") { it.text }
        assertEquals("Recovered", text)
        assertEquals(2, server.requestCount)
    }
}
