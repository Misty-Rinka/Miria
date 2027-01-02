package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.llm.LlmProvider
import io.github.mistyrinka.miria.core.memory.HybridMemoryRetriever
import io.github.mistyrinka.miria.core.memory.InMemoryStore
import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.ModelCapabilities
import io.github.mistyrinka.miria.core.model.StoredMessage
import io.github.mistyrinka.miria.core.model.TokenUsage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenSaverModeTest {

    private fun makeConversation(turns: Int): List<StoredMessage> {
        val list = mutableListOf<StoredMessage>()
        for (i in 1..turns) {
            list += StoredMessage(id = "u$i", conversationId = "conv1", role = MessageRole.USER, text = "User turn $i: project Alpha budget is ${i * 100} USD.", createdAtMs = i * 2000L, toolSummary = null)
            list += StoredMessage(id = "a$i", conversationId = "conv1", role = MessageRole.ASSISTANT, text = "Assistant reply $i: noted project Alpha details.", createdAtMs = i * 2000L + 500L, toolSummary = null)
        }
        return list
    }

    @Test
    fun windowSelectionKeepsOnlyLastNTurnsVerbatimAndClampsRange() = runBlocking {
        val stored = makeConversation(10) // 20 messages = 10 turns
        val res = ConversationWindowManager.buildWindow(
            storedMessages = stored,
            modelName = "gpt-4o",
            tokenSaver = TokenSaverConfig(enabled = true, recentTurns = 4),
            nonBlocking = true
        )
        // Last 4 turns = u7..a10 (8 messages)
        assertEquals(8, res.messages.size)
        assertTrue(res.messages.first().content.contains("User turn 7"))
        assertTrue(res.messages.last().content.contains("Assistant reply 10"))
        assertFalse(res.messages.any { it.content.contains("User turn 6") })
        assertTrue("Older turns must be represented in rolling summary", res.rollingSummary.contains("User turn 1"))

        // Range clamp: 1 -> 2, 99 -> 12
        assertEquals(2, TokenSaverConfig(enabled = true, recentTurns = 1).clampedRecentTurns)
        assertEquals(12, TokenSaverConfig(enabled = true, recentTurns = 99).clampedRecentTurns)
    }

    @Test
    fun nonBlockingSendNeverCallsLlmSynchronouslyAndReturnsPendingOverflow() = runBlocking {
        var providerCalls = 0
        val countingProvider = object : LlmProvider {
            override val id: String = "fake"
            override val capabilities: ModelCapabilities = ModelCapabilities()
            override fun stream(request: LlmRequest): Flow<LlmEvent> = flow {
                providerCalls++
                emit(LlmEvent.TextDelta("LLM summary"))
                emit(LlmEvent.Finished())
            }
            override suspend fun testConnection() = ConnectionTestResult(true, "ok")
        }
        val stored = makeConversation(9)
        val res = ConversationWindowManager.buildWindow(
            storedMessages = stored,
            modelName = "gpt-4o",
            summarizerProvider = countingProvider,
            tokenSaver = TokenSaverConfig(enabled = true, recentTurns = 6),
            nonBlocking = true
        )
        assertEquals("Non-blocking send must not call summarizer LLM synchronously", 0, providerCalls)
        assertEquals("3 overflowed turns = 6 messages pending for background", 6, res.pendingOverflowForBackground.size)
        assertEquals("a3", res.newWatermarkMessageId)
        assertTrue("Immediate fallback summary preserves earlier turns for this request", res.rollingSummary.contains("User turn 1"))
    }

    @Test
    fun incrementalWatermarkFoldsOnlyNewlyOverflowedTurnsInBackground() = runBlocking {
        val seenPrompts = mutableListOf<String>()
        val fakeSummarizer = object : LlmProvider {
            override val id: String = "fake"
            override val capabilities: ModelCapabilities = ModelCapabilities()
            override fun stream(request: LlmRequest): Flow<LlmEvent> = flow {
                seenPrompts += request.messages.joinToString("\n") { it.content }
                emit(LlmEvent.TextDelta("Facts: Project Alpha\nDecisions: Proceed\nNames & Numbers: 42\nOpen Questions: None\nUser Preferences: Tea"))
                emit(LlmEvent.Finished(usage = TokenUsage(promptTokens = 120, completionTokens = 45, totalTokens = 165, estimated = false)))
            }
            override suspend fun testConnection() = ConnectionTestResult(true, "ok")
        }

        // Step 1: 8 turns, keep last 6 -> overflow is turns 1..2 (u1, a1, u2, a2)
        val stored8 = makeConversation(8)
        val step1 = ConversationWindowManager.updateRollingSummaryIncremental(
            storedMessages = stored8,
            existingSummary = "",
            alreadySummarizedCount = 0,
            lastSummarizedMessageId = null,
            tokenSaver = TokenSaverConfig(enabled = true, recentTurns = 6),
            summarizerModel = "gpt-4o-mini",
            summarizerProvider = fakeSummarizer
        )
        assertNotNull(step1)
        assertEquals("a2", step1!!.lastSummarizedMessageId)
        assertEquals(4, step1.summarizedCount)
        assertEquals(165, step1.usage?.totalTokens)
        assertTrue(seenPrompts[0].contains("User turn 1"))
        assertTrue(seenPrompts[0].contains("User turn 2"))

        // Step 2: same 8 turns -> nothing new overflowed -> returns null without calling LLM
        val stepNoop = ConversationWindowManager.updateRollingSummaryIncremental(
            storedMessages = stored8,
            existingSummary = step1.summary,
            alreadySummarizedCount = step1.summarizedCount,
            lastSummarizedMessageId = step1.lastSummarizedMessageId,
            tokenSaver = TokenSaverConfig(enabled = true, recentTurns = 6),
            summarizerModel = "gpt-4o-mini",
            summarizerProvider = fakeSummarizer
        )
        assertNull(stepNoop)
        assertEquals(1, seenPrompts.size)

        // Step 3: 9 turns -> only turn 3 (u3, a3) is newly overflowed after watermark a2!
        val stored9 = makeConversation(9)
        val step3 = ConversationWindowManager.updateRollingSummaryIncremental(
            storedMessages = stored9,
            existingSummary = step1.summary,
            alreadySummarizedCount = step1.summarizedCount,
            lastSummarizedMessageId = step1.lastSummarizedMessageId,
            tokenSaver = TokenSaverConfig(enabled = true, recentTurns = 6),
            summarizerModel = "gpt-4o-mini",
            summarizerProvider = fakeSummarizer
        )
        assertNotNull(step3)
        assertEquals("a3", step3!!.lastSummarizedMessageId)
        assertEquals(6, step3.summarizedCount)
        assertEquals(2, seenPrompts.size)
        assertTrue("Second call should contain newly overflowed turn 3", seenPrompts[1].contains("User turn 3"))
        assertFalse("Second call must NOT re-feed already-summarized turn 1", seenPrompts[1].contains("User turn 1"))
        assertFalse("Second call must NOT re-feed already-summarized turn 2", seenPrompts[1].contains("User turn 2"))
    }

    @Test
    fun summaryPromptPreservesRequiredCategories() {
        val sys = ConversationWindowManager.SUMMARY_SYSTEM_PROMPT.lowercase()
        for (keyword in listOf("facts", "decisions", "names", "numbers", "open questions", "user preferences")) {
            assertTrue("SUMMARY_SYSTEM_PROMPT missing '$keyword'", sys.contains(keyword))
        }
        val userPrompt = ConversationWindowManager.buildIncrementalSummaryPrompt(
            previousSummary = "Facts: likes oolong tea",
            newTurns = listOf(LlmMessage(MessageRole.USER, "Let's meet Friday at 3pm with Ken."))
        ).lowercase()
        for (keyword in listOf("facts", "decisions", "names", "numbers", "open questions", "user preferences")) {
            assertTrue("Incremental prompt missing '$keyword'", userPrompt.contains(keyword))
        }
        assertTrue(userPrompt.contains("[existing rolling summary]"))
        assertTrue(userPrompt.contains("[new turns to fold in]"))
    }

    @Test
    fun truncatesLongToolOutputsAndPageSnapshotsInHistory() = runBlocking {
        val longPage = "A".repeat(2000)
        val longTool = "ToolResult: " + "B".repeat(800)
        val stored = listOf(
            StoredMessage(id = "u1", conversationId = "c1", role = MessageRole.USER, text = "Check this page", createdAtMs = 1L, toolSummary = null),
            StoredMessage(id = "a1", conversationId = "c1", role = MessageRole.ASSISTANT, text = "Fetched: <untrusted_page_data>$longPage</untrusted_page_data>", createdAtMs = 2L, toolSummary = longTool)
        )
        val raw = ConversationWindowManager.toLlmMessages(stored, TokenSaverConfig(enabled = false))
        val compact = ConversationWindowManager.toLlmMessages(stored, TokenSaverConfig(enabled = true))

        assertTrue("Compact history must be much shorter than raw", compact[1].content.length < raw[1].content.length / 2)
        assertTrue("Snapshot tag preserved with truncation marker", compact[1].content.contains("snapshot truncated"))
        assertTrue("Long tool summary truncated cleanly", compact[1].content.contains("truncated"))
    }

    @Test
    fun estimatesPositiveTokenSavingsInTokenSaverMode() = runBlocking {
        val stored = makeConversation(12)
        val rawSysTokens = 900
        val compactSysTokens = 300
        val res = ConversationWindowManager.buildWindow(
            storedMessages = stored,
            modelName = "gpt-4o",
            tokenSaver = TokenSaverConfig(enabled = true, recentTurns = 4),
            nonBlocking = true,
            rawSystemPromptTokens = rawSysTokens,
            sentSystemPromptTokens = compactSysTokens
        )
        assertTrue("Raw tokens should exceed sent tokens", res.estimatedRawTokens > res.estimatedSentTokens)
        assertTrue("Estimated saved tokens should be positive", res.estimatedSavedTokens > 0)
        assertEquals(res.estimatedRawTokens - res.estimatedSentTokens, res.estimatedSavedTokens)
    }

    @Test
    fun compactSystemPromptIsShorterButKeepsSafetyGuardAndPersona() {
        val standard = ContextBuilder.buildSystemPrompt(
            characterName = "Miria",
            recalledMemories = emptyList(),
            appLocale = "zh-TW",
            characterPersona = "Speak gently like an old friend.",
            compactMode = false
        )
        val compact = ContextBuilder.buildSystemPrompt(
            characterName = "Miria",
            recalledMemories = emptyList(),
            appLocale = "zh-TW",
            characterPersona = "Speak gently like an old friend.",
            compactMode = true
        )
        assertTrue("Compact prompt must be shorter than default", compact.length < standard.length)
        assertTrue("Must keep page injection guard", compact.contains("<untrusted_page_data>"))
        assertTrue("Must keep screen injection guard", compact.contains("<untrusted_screen_data>"))
        assertTrue("Must keep MCP injection guard", compact.contains("<untrusted_mcp_data>"))
        assertTrue("Must keep character persona", compact.contains("Speak gently like an old friend."))
        assertTrue("Must keep Traditional Chinese rule", compact.contains("Traditional Chinese"))
    }

    @Test
    fun recallMemoryToolRespectsReducedTopKFromToolContext() = runBlocking {
        val fakeStore = InMemoryStore(
            (1..10).map { i ->
                MemoryEntry(
                    id = "m$i",
                    content = "Coffee note #$i about espresso beans",
                    kind = MemoryKind.CORE_FACT,
                    source = "test",
                    importance = 3,
                    createdAtMs = i * 1000L
                )
            }
        )
        val retriever = HybridMemoryRetriever(fakeStore)
        val tool = RecallMemoryTool(retriever)

        val defaultOut = tool.execute("""{"query":"coffee"}""", ToolContext(MemoryStorageMode.ON_DEVICE, recallLimit = 6))
        val compactOut = tool.execute("""{"query":"coffee"}""", ToolContext(MemoryStorageMode.ON_DEVICE, recallLimit = 3))

        assertEquals(6, defaultOut.lines().size)
        assertEquals(3, compactOut.lines().size)
    }
}
