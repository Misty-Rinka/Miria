package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.llm.LlmProvider
import io.github.mistyrinka.miria.core.memory.HybridMemoryRetriever
import io.github.mistyrinka.miria.core.memory.InMemoryStore
import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ModelCapabilities
import io.github.mistyrinka.miria.core.model.StopReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AgentLoopTest {

    @Test
    fun agentExecutesToolCallAndCompletesTurn() = runTest {
        val store = InMemoryStore()
        val fixedTime = ZonedDateTime.of(2027, 1, 1, 22, 30, 0, 0, ZoneId.of("Asia/Hong_Kong"))
        val registry = ToolRegistry(
            listOf(
                GetTimeTool { fixedTime },
                RememberFactTool(store),
                RecallMemoryTool(HybridMemoryRetriever(store))
            )
        )

        var step = 0
        val fakeProvider = object : LlmProvider {
            override val id = "fake"
            override val capabilities = ModelCapabilities()
            override fun stream(request: LlmRequest): Flow<LlmEvent> {
                step++
                return if (step == 1) {
                    flowOf(
                        LlmEvent.Started,
                        LlmEvent.ToolCallStarted(0, "c1", "get_time"),
                        LlmEvent.ToolCallArgsDelta(0, "{}"),
                        LlmEvent.ToolCallFinished(0),
                        LlmEvent.ToolCallStarted(1, "c2", "remember_fact"),
                        LlmEvent.ToolCallArgsDelta(1, """{"fact":"Prefers dark roast coffee","kind":"PREFERENCE"}"""),
                        LlmEvent.ToolCallFinished(1),
                        LlmEvent.Finished(StopReason.TOOL_USE)
                    )
                } else {
                    assertTrue(request.messages.any { it.role == MessageRole.TOOL && it.content.contains("2027-01-01") })
                    flowOf(
                        LlmEvent.Started,
                        LlmEvent.TextDelta("It is 22:30 HKT, and I remembered your coffee preference."),
                        LlmEvent.Finished(StopReason.END_TURN)
                    )
                }
            }
            override suspend fun testConnection() = ConnectionTestResult(true, "ok")
        }

        val loop = AgentLoop(registry)
        val events = loop.runTurn(
            provider = fakeProvider,
            modelName = "demo",
            systemPrompt = "You are Miria.",
            history = listOf(LlmMessage(MessageRole.USER, "What time is it and remember I like dark roast coffee"))
        ).toList()

        val completed = events.filterIsInstance<AgentEvent.Completed>().single()
        assertEquals("It is 22:30 HKT, and I remembered your coffee preference.", completed.finalText)
        assertEquals(2, completed.toolLog.size)
        assertTrue(store.listAll().any { it.content == "Prefers dark roast coffee" })
    }
}
