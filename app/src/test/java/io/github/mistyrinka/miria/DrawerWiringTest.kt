package io.github.mistyrinka.miria

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DrawerWiringTest {
    @Test
    fun sharpDrawerLayerForwardsEveryItemCallback() {
        val file = File("src/main/java/io/github/mistyrinka/miria/ui/screens/DrawerHost.kt")
        val src = file.readText()
        val sharp = src.substringAfter("// Sharp drawer layer").substringBefore("// 2. Soft diffuse shadow")
        listOf(
            "onQuestionCardClick = onQuestionCardClick",
            "onNewChatClick = onNewChatClick",
            "onHistoryClick = onHistoryClick",
            "onModelsClick = onModelsClick",
            "onMemoryClick = onMemoryClick",
            "onCharacterClick = onCharacterClick",
            "onSummaryClick = onSummaryClick",
            "onCreditsClick = onCreditsClick",
            "onDisplayClick = onDisplayClick",
            "onPrivacyClick = onPrivacyClick",
            "onLanguageClick = onLanguageClick",
            "onSignOutClick = onSignOutClick"
        ).forEach { expected ->
            assertTrue("Missing drawer wiring: $expected", sharp.contains(expected))
        }
        assertTrue(src.contains("verticalScroll"))
    }
}
