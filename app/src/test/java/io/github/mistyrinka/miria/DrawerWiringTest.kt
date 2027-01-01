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
            "onMemoryClick = onMemoryClick",
            "onTodosClick = onTodosClick",
            "onCharacterClick = onCharacterClick",
            "onUsageClick = onUsageClick",
            "onSettingsClick = onSettingsClick",
            "onSignOutClick = onSignOutClick"
        ).forEach { expected ->
            assertTrue("Missing drawer wiring: $expected", sharp.contains(expected))
        }
        assertTrue(src.contains("verticalScroll"))
    }

    @Test
    fun secondaryScreensUseSharedBackButton() {
        val screens = listOf(
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/CharacterPickerScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/SummarySettingsScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/ModelsSettingsScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/MemorySettingsScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/UsageSettingsScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/FontSettingsScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/AboutLicensesScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/PermissionsScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/DrawerSubpages.kt",
            "../feature/chat/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/FocusedCharacterScreen.kt",
            "../feature/chat/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/CallScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/SettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/ProactiveSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/TodosScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/NotificationSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/BrowserSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/AppControlSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/AppControlDisclosureScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/McpSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/VoiceSettingsScreen.kt",
            "../feature/chat/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/VoiceModeScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/CharacterStoreScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/AdvancedSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/ConversationHistoryScreen.kt"
        )
        screens.forEach { path ->
            assertTrue("Missing back button: $path", File(path).readText().contains("MiriaBackButton("))
        }
    }
}
