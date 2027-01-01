package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.MemoryEntry
import org.junit.Assert.*
import org.junit.Test

class ContextBuilderTest {
    @Test fun defaultPromptDefinesToneAndLanguageRules() {
        val prompt = ContextBuilder.buildSystemPrompt("Dawn Mist", emptyList(), appLocale = "zh-TW")
        assertTrue(prompt.contains("calm, attentive, concise"))
        assertTrue(prompt.contains("exact language and script"))
        assertTrue(prompt.contains("Traditional Chinese"))
        assertTrue(prompt.contains("never switch to Simplified Chinese"))
        assertTrue(prompt.contains("Never use emoji"))
        assertTrue(prompt.contains("unless the user asks for a list"))
        assertTrue(prompt.contains("without excessive apologies"))
        assertTrue(prompt.contains("Active app locale: zh-TW (Traditional Chinese)"))
        for (emoji in listOf("🙂", "😊", "😀")) assertFalse(prompt.contains(emoji))
    }

    @Test fun resolvesLocalesAndScriptVariants() {
        val cases = mapOf(
            "zh-Hant-HK" to "Traditional Chinese",
            "zh_TW" to "Traditional Chinese",
            "zh-CN" to "Simplified Chinese",
            "ko-KR" to "Korean",
            "en-US" to "English"
        )
        cases.forEach { (tag, language) ->
            assertTrue(tag, ContextBuilder.buildSystemPrompt("Miria", emptyList(), tag).contains("(" + language + ")."))
        }
    }

    @Test fun customPromptReplacesDefaultAndKeepsContext() {
        val memory = MemoryEntry(id = "m1", content = "Prefers tea")
        val prompt = ContextBuilder.buildSystemPrompt("Miria", listOf(memory), "ko", "Speak like a quiet librarian.")
        assertTrue(prompt.contains("Speak like a quiet librarian."))
        assertFalse(prompt.contains(ContextBuilder.DEFAULT_SYSTEM_PROMPT))
        assertTrue(prompt.contains("Prefers tea"))
        assertTrue(prompt.contains("Korean"))
        assertEquals(
            ContextBuilder.buildSystemPrompt("Miria", emptyList(), "en"),
            ContextBuilder.buildSystemPrompt("Miria", emptyList(), "en", "  ")
        )
    }
}
