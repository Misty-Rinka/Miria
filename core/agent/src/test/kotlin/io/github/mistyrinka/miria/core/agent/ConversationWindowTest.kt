package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.StoredMessage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationWindowTest {

    @Test
    fun keepsMoreThanTwentyMessagesVerbatimWithinGenerousTokenBudget() = runBlocking {
        val stored = (1..30).map { i ->
            StoredMessage(
                id = "m$i",
                conversationId = "main",
                role = if (i % 2 == 1) MessageRole.USER else MessageRole.ASSISTANT,
                text = if (i == 1) "我叫 James，喜歡高山烏龍茶。" else "第 $i 則對話訊息內容。",
                createdAtMs = i * 1000L,
                toolSummary = if (i == 4) "get_time" else null
            )
        }
        val window = ConversationWindowManager.buildWindow(
            storedMessages = stored,
            modelName = "gpt-4o"
        )
        assertEquals(30, window.messages.size)
        assertTrue(window.messages.first().content.contains("高山烏龍茶"))
        assertTrue("Tool summary must be preserved on assistant turn", window.messages[3].content.contains("get_time"))
    }

    @Test
    fun summarizesOverflowingOlderTurnsInsteadOfSilentlyDroppingThem() = runBlocking {
        val stored = listOf(
            StoredMessage("m1", "main", MessageRole.USER, "我的護照號碼尾碼是 9981，下週二飛東京。", 1000L),
            StoredMessage("m2", "main", MessageRole.ASSISTANT, "好的，已記下你下週二飛東京的行程。", 2000L),
            StoredMessage("m3", "main", MessageRole.USER, "這是一段很長的討論內容 " + "細節文字 ".repeat(60), 3000L),
            StoredMessage("m4", "main", MessageRole.ASSISTANT, "回覆很長的內容 " + "分析段落 ".repeat(60), 4000L),
            StoredMessage("m5", "main", MessageRole.USER, "我下週二要飛去哪裡？", 5000L)
        )
        // Use a tight token budget to force rolling summary of older turns
        val window = ConversationWindowManager.buildWindow(
            storedMessages = stored,
            modelName = "gpt-4o",
            maxHistoryTokens = 120
        )
        assertTrue("Latest user message must remain verbatim", window.messages.last().content.contains("我下週二要飛去哪裡"))
        assertTrue("Older turns must be summarized instead of silently dropped", window.rollingSummary.contains("飛東京"))
        assertTrue(window.summarizedCount > 0)
    }

    @Test
    fun buildSystemPromptPreservesDefaultGuardWhenCustomPersonaAndSummaryProvided() {
        val prompt = ContextBuilder.buildSystemPrompt(
            characterName = "Miria",
            recalledMemories = emptyList(),
            appLocale = "zh-TW",
            customSystemPrompt = null,
            conversationSummary = "- User: 喜歡烏龍茶",
            characterPersona = "Speak gently."
        )
        assertTrue("DEFAULT_SYSTEM_PROMPT must never be overwritten", prompt.contains("Prompt-Injection Guard"))
        assertTrue("Custom persona must be appended", prompt.contains("Speak gently."))
        assertTrue("Rolling conversation summary must be injected", prompt.contains("[Earlier Conversation Summary]"))
        assertTrue(prompt.contains("喜歡烏龍茶"))
    }
}
