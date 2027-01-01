package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ProviderConfig
import io.github.mistyrinka.miria.core.model.ProviderType
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProviderConversationHistoryTest {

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

    private fun multiTurnHistory(): List<LlmMessage> = listOf(
        LlmMessage(MessageRole.USER, "我的秘密代號是藍鯨 42，請記住。"),
        LlmMessage(MessageRole.ASSISTANT, "好的，我記住了你的代號是藍鯨 42。"),
        LlmMessage(MessageRole.ASSISTANT, "[早安簡報] 今天台北多雲時晴 20 度。"),
        LlmMessage(MessageRole.ASSISTANT, ""),
        LlmMessage(MessageRole.USER, "我剛剛一開始說的秘密代號是什麼？")
    )

    @Test
    fun openAiCompatibleSendsFullEarlierConversationHistory() = runBlocking {
        val sse = "data: " + """{"choices":[{"delta":{"content":"藍鯨 42"},"finish_reason":"stop"}]}""" + "\n\ndata: [DONE]\n\n"
        server.enqueue(MockResponse().setHeader("Content-Type", "text/event-stream").setBody(sse))
        val cfg = ProviderConfig(
            id = "oai",
            displayName = "OpenAI",
            type = ProviderType.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString(),
            modelName = "gpt-4o"
        )
        val provider = OpenAiCompatibleProvider(cfg, "sk-test")
        provider.stream(
            LlmRequest(model = "gpt-4o", systemPrompt = "You are Miria.", messages = multiTurnHistory())
        ).toList()

        val reqBody = server.takeRequest().body.readUtf8()
        assertTrue("Earlier user turn missing in OpenAI request", reqBody.contains("藍鯨 42"))
        assertTrue("Proactive assistant turn missing in OpenAI request", reqBody.contains("早安簡報"))
        assertTrue("Latest user turn missing in OpenAI request", reqBody.contains("我剛剛一開始說的秘密代號是什麼"))
    }

    @Test
    fun anthropicSendsFullEarlierConversationHistoryAndMergesConsecutiveAssistantTurns() = runBlocking {
        val sse = "event: message_stop\ndata: " + """{"type":"message_stop"}""" + "\n\n"
        server.enqueue(MockResponse().setHeader("Content-Type", "text/event-stream").setBody(sse))
        val cfg = ProviderConfig(
            id = "ant",
            displayName = "Anthropic",
            type = ProviderType.ANTHROPIC,
            baseUrl = server.url("/v1").toString(),
            modelName = "claude-sonnet-4-5"
        )
        val provider = AnthropicMessagesProvider(cfg, "sk-ant-test")
        provider.stream(
            LlmRequest(model = "claude-sonnet-4-5", systemPrompt = "You are Miria.", messages = multiTurnHistory())
        ).toList()

        val reqBody = server.takeRequest().body.readUtf8()
        assertTrue("Earlier user turn missing in Anthropic request", reqBody.contains("藍鯨 42"))
        assertTrue("Proactive assistant turn missing in Anthropic request", reqBody.contains("早安簡報"))
        assertTrue("Latest user turn missing in Anthropic request", reqBody.contains("我剛剛一開始說的秘密代號是什麼"))
        assertTrue("Empty assistant content should not be sent to Anthropic", !reqBody.contains(""""content":""""""))
    }

    @Test
    fun geminiSendsFullEarlierConversationHistoryWithModelRoleAndNoEmptyParts() = runBlocking {
        val sse = "data: " + """{"candidates":[{"content":{"parts":[{"text":"藍鯨 42"}]},"finishReason":"STOP"}]}""" + "\n\n"
        server.enqueue(MockResponse().setHeader("Content-Type", "text/event-stream").setBody(sse))
        val cfg = ProviderConfig(
            id = "gem",
            displayName = "Gemini",
            type = ProviderType.GEMINI,
            baseUrl = server.url("/v1beta").toString(),
            modelName = "gemini-2.5-flash"
        )
        val provider = GeminiProvider(cfg, "AIza-test")
        provider.stream(
            LlmRequest(model = "gemini-2.5-flash", systemPrompt = "You are Miria.", messages = multiTurnHistory())
        ).toList()

        val reqBody = server.takeRequest().body.readUtf8()
        assertTrue("Earlier user turn missing in Gemini request", reqBody.contains("藍鯨 42"))
        assertTrue("Proactive assistant turn missing in Gemini request", reqBody.contains("早安簡報"))
        assertTrue("Gemini must map assistant role to 'model'", reqBody.contains(""""role":"model""""))
        assertTrue("Gemini must not emit empty parts array", !reqBody.contains(""""parts":[]"""))
    }
}
