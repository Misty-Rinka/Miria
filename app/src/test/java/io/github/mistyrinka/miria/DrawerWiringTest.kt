package io.github.mistyrinka.miria

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DrawerWiringTest {

    @Test
    fun drawerHasNoLogoutNoSeparateStoreNoUsageAndWiresRemainingCallbacks() {
        val drawerHost = File("src/main/java/io/github/mistyrinka/miria/ui/screens/DrawerHost.kt").readText()
        // Removed in v0.14.0
        assertFalse("Drawer must not contain logout label", drawerHost.contains("drawer_sign_out"))
        assertFalse("Drawer must not contain onSignOutClick", drawerHost.contains("onSignOutClick"))
        assertFalse("Drawer must not contain separate character store entry", drawerHost.contains("drawer_character_store"))
        assertFalse("Drawer must not contain separate usage entry", drawerHost.contains("drawer_usage"))

        // Active callbacks forwarded cleanly
        val expected = listOf(
            "onQuestionCardClick = onQuestionCardClick",
            "onNewChatClick = onNewChatClick",
            "onHistoryClick = onHistoryClick",
            "onSettingsClick = onSettingsClick",
            "onMemoryClick = onMemoryClick",
            "onTodosClick = onTodosClick",
            "onCharacterClick = onCharacterClick"
        )
        expected.forEach { snippet ->
            assertTrue("DrawerHost.kt missing forwarding: $snippet", drawerHost.contains(snippet))
        }

        val miriaApp = File("src/main/java/io/github/mistyrinka/miria/MiriaApp.kt").readText()
        assertFalse("MiriaApp must not reference SignOutConfirmDialog", miriaApp.contains("SignOutConfirmDialog"))
        assertFalse("MiriaApp must not reference onSignOutClick", miriaApp.contains("onSignOutClick"))
        assertTrue("MiriaApp must wire CharacterHubScreen", miriaApp.contains("CharacterHubScreen("))
        assertTrue("MiriaApp must wire DiagnosticsScreen", miriaApp.contains("DiagnosticsScreen("))
    }

    @Test
    fun settingsFollowsEtaLayoutAndContainsUsageCharacterHubAndDiagnostics() {
        val settingsSrc = File("src/main/java/io/github/mistyrinka/miria/ui/screens/SettingsScreen.kt").readText()
        assertTrue("Settings must attribute Eta (GPL-3.0)", settingsSrc.contains("Mangi-11/Eta"))
        assertTrue("Settings must use EtaSmallTitle", settingsSrc.contains("EtaSmallTitle("))
        assertTrue("Settings must use EtaSettingsGroupCard", settingsSrc.contains("EtaSettingsGroupCard"))
        assertTrue("Settings must use EtaArrowPreference", settingsSrc.contains("EtaArrowPreference("))
        assertTrue("Settings must include Usage", settingsSrc.contains("MiriaScreen.Usage"))
        assertTrue("Settings must include unified CharacterPicker", settingsSrc.contains("MiriaScreen.CharacterPicker"))
        assertTrue("Settings must include Diagnostics", settingsSrc.contains("MiriaScreen.Diagnostics"))
        assertFalse("Settings must not have separate CharacterStore entry", settingsSrc.contains("MiriaScreen.CharacterStore"))

        val notice = File("../NOTICE").readText()
        assertTrue("NOTICE must attribute Mangi-11/Eta under GPL-3.0", notice.contains("Mangi-11/Eta") && notice.contains("GPL-3.0"))
    }

    @Test
    fun allSubscreensHaveMiriaBackButton() {
        val screens = listOf(
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/AboutLicensesScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/PermissionsScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/DrawerSubpages.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/CharacterHubScreen.kt",
            "../feature/settings/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/CharacterStoreScreen.kt",
            "../feature/chat/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/FocusedCharacterScreen.kt",
            "../feature/chat/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/CallScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/SettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/DiagnosticsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/ProactiveSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/TodosScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/NotificationSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/BrowserSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/AppControlSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/AppControlDisclosureScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/McpSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/VoiceSettingsScreen.kt",
            "../feature/chat/src/main/kotlin/io/github/mistyrinka/miria/ui/screens/VoiceModeScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/AdvancedSettingsScreen.kt",
            "src/main/java/io/github/mistyrinka/miria/ui/screens/ConversationHistoryScreen.kt"
        )
        screens.forEach { path ->
            assertTrue("Missing back button: $path", File(path).readText().contains("MiriaBackButton("))
        }
    }
}
