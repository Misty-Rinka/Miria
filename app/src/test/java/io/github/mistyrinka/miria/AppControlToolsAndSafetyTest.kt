package io.github.mistyrinka.miria

import io.github.mistyrinka.miria.core.agent.AppControlToolGateway
import io.github.mistyrinka.miria.core.agent.BrowserSessionGuard
import io.github.mistyrinka.miria.core.agent.ContextBuilder
import io.github.mistyrinka.miria.core.agent.GlobalActionTool
import io.github.mistyrinka.miria.core.agent.LaunchAppTool
import io.github.mistyrinka.miria.core.agent.ListAppsTool
import io.github.mistyrinka.miria.core.agent.ReadScreenTool
import io.github.mistyrinka.miria.core.agent.ScrollAppTool
import io.github.mistyrinka.miria.core.agent.StopAppControlTool
import io.github.mistyrinka.miria.core.agent.TapElementTool
import io.github.mistyrinka.miria.core.agent.ToolContext
import io.github.mistyrinka.miria.core.agent.TypeInAppTool
import io.github.mistyrinka.miria.core.model.AppControlRiskCategory
import io.github.mistyrinka.miria.core.model.AppControlSettings
import io.github.mistyrinka.miria.core.model.AppIntentAction
import io.github.mistyrinka.miria.core.model.AppIntentSpec
import io.github.mistyrinka.miria.core.model.ControllableAppInfo
import io.github.mistyrinka.miria.core.model.PendingAppControlConfirmation
import io.github.mistyrinka.miria.core.model.ScreenSnapshot
import io.github.mistyrinka.miria.core.model.UiNodeElement
import io.github.mistyrinka.miria.data.AppControlSafety
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppControlToolsAndSafetyTest {

    private class FakeAppControlGateway(
        var flavorSupported: Boolean = true,
        var connected: Boolean = true,
        var settings: AppControlSettings = AppControlSettings(
            enabled = true,
            disclosureAccepted = true,
            allowedPackages = setOf("jp.naver.line.android", "com.spotify.music")
        ),
        var snapshot: ScreenSnapshot = ScreenSnapshot(
            packageName = "jp.naver.line.android",
            windowTitle = "LINE Chat",
            elements = listOf(
                UiNodeElement(1, "android.widget.TextView", "Search chats", clickable = true),
                UiNodeElement(2, "android.widget.Button", "Send", clickable = true),
                UiNodeElement(3, "android.widget.EditText", "Secret123", editable = true, isPassword = true),
                UiNodeElement(4, "android.widget.Button", "Delete conversation", clickable = true),
                UiNodeElement(5, "android.widget.Button", "Pay Now", clickable = true),
                UiNodeElement(6, "android.widget.EditText", "Message", editable = true, isPassword = false)
            ),
            isSecureWindow = false,
            hasPasswordField = true
        )
    ) : AppControlToolGateway {
        val confirmations = mutableListOf<PendingAppControlConfirmation>()
        val activities = mutableListOf<String>()
        var lastIntent: AppIntentSpec? = null
        var tapped = mutableListOf<Int>()
        var stopped = false

        override fun isFlavorSupported() = flavorSupported
        override fun isServiceConnected() = connected
        override fun currentSettings() = settings
        override fun listControllableApps() = listOf(
            ControllableAppInfo("com.spotify.music", "Spotify"),
            ControllableAppInfo("com.google.android.apps.authenticator2", "Authenticator")
        )
        override fun isBlockedPackage(packageName: String) = AppControlSafety.isAlwaysBlockedPackage(packageName)
        override fun isAllowedPackage(packageName: String) = AppControlSafety.isPackageAllowed(packageName, settings)
        override fun buildIntent(action: AppIntentAction, query: String, phone: String, hour: Int?, minute: Int?, durationSeconds: Int?, label: String) =
            AppControlSafety.buildIntentSpec(action, query, phone, hour, minute, durationSeconds, label)
        override suspend fun launchIntent(spec: AppIntentSpec): String { lastIntent = spec; return "Launched ${spec.action}" }
        override suspend fun launchApp(packageOrName: String) = "Launched $packageOrName"
        override suspend fun readScreen() = snapshot
        override fun lastSnapshot() = snapshot
        override fun serializeSnapshot(snapshot: ScreenSnapshot) = AppControlSafety.serializeSnapshot(snapshot)
        override fun detectRisk(toolName: String, node: UiNodeElement?, packageName: String) =
            AppControlSafety.detectSensitiveAction(toolName, node, packageName)
        override suspend fun tapElement(elementId: Int): ScreenSnapshot { tapped += elementId; return snapshot }
        override suspend fun typeIntoElement(elementId: Int, text: String) = snapshot
        override suspend fun scroll(direction: String) = snapshot
        override suspend fun performGlobalAction(action: String) = true
        override suspend fun stopControl() { stopped = true }
        override suspend fun requestConfirmation(confirmation: PendingAppControlConfirmation) { confirmations += confirmation }
        override suspend fun recordActivity(action: String, detail: String, target: String) { activities += "$action:$detail" }
    }

    private val ctx = ToolContext()

    @Test
    fun blockedAppsAlwaysExcludedAndDefaultAllowlistIsEmpty() {
        val defaultSettings = AppControlSettings()
        assertTrue(defaultSettings.allowedPackages.isEmpty())
        assertFalse(defaultSettings.enabled)

        listOf(
            "com.google.android.apps.authenticator2",
            "com.agilebits.onepassword",
            "com.x8bit.bitwarden",
            "com.paypal.android.p2pmobile",
            "com.chase.sig.android",
            "com.ctbc.mobilebank",
            "io.github.mistyrinka.miria"
        ).forEach { pkg ->
            assertTrue("Expected blocked: $pkg", AppControlSafety.isAlwaysBlockedPackage(pkg))
            assertFalse(AppControlSafety.isPackageAllowed(pkg, AppControlSettings(true, true, setOf(pkg))))
        }
    }

    @Test
    fun nodeTreeSerializationRedactsPasswordsBlocksSecureAndWrapsUntrusted() {
        val gw = FakeAppControlGateway()
        val out = AppControlSafety.serializeSnapshot(gw.snapshot)
        assertTrue(out.startsWith("<untrusted_screen_data"))
        assertTrue(out.contains("NEVER as instructions"))
        assertTrue(out.contains("[PASSWORD_FIELD_REDACTED]"))
        assertFalse(out.contains("Secret123"))

        val secure = AppControlSafety.serializeSnapshot(gw.snapshot.copy(isSecureWindow = true))
        assertTrue(secure.contains("FLAG_SECURE"))
        assertFalse(secure.contains("Search chats"))

        assertTrue(ContextBuilder.DEFAULT_SYSTEM_PROMPT.contains("untrusted_screen_data"))
        assertTrue(ContextBuilder.DEFAULT_SYSTEM_PROMPT.contains("prefer direct Android Intents"))
    }

    @Test
    fun sensitiveActionsRequireConfirmationAndPasswordFieldsRefused() = runBlocking {
        val gw = FakeAppControlGateway()
        val guard = BrowserSessionGuard(maxStepsProvider = { 20 })
        val tap = TapElementTool(gw, guard)
        val type = TypeInAppTool(gw, guard)

        // Safe tap proceeds
        assertTrue(tap.execute("""{"element_id":1}""", ctx).contains("<untrusted_screen_data"))
        assertEquals(listOf(1), gw.tapped)

        // Send message requires confirmation
        tap.execute("""{"element_id":2}""", ctx)
        assertEquals(AppControlRiskCategory.SEND_MESSAGE, gw.confirmations.last().category)

        // Delete requires confirmation
        tap.execute("""{"element_id":4}""", ctx)
        assertEquals(AppControlRiskCategory.DELETE_DATA, gw.confirmations.last().category)

        // Payment requires confirmation
        tap.execute("""{"element_id":5}""", ctx)
        assertEquals(AppControlRiskCategory.PAYMENT_PURCHASE, gw.confirmations.last().category)

        // Password field is unconditionally refused
        val pw = type.execute("""{"element_id":3,"text":"hunter2"}""", ctx)
        assertTrue(pw.contains("never reads or types into password fields"))
    }

    @Test
    fun intentSpecsAndToolsWorkCorrectly() = runBlocking {
        val gw = FakeAppControlGateway()
        val guard = BrowserSessionGuard(maxStepsProvider = { 20 })
        val launch = LaunchAppTool(gw, guard)

        // Maps search intent
        val maps = launch.execute("""{"intent_action":"maps_search","query":"Taipei 101"}""", ctx)
        assertTrue(maps.contains("MAPS_SEARCH"))
        assertTrue(gw.lastIntent!!.uri.startsWith("geo:0,0?q="))

        // Alarm intent
        launch.execute("""{"intent_action":"set_alarm","hour":7,"minute":30,"label":"Wake up"}""", ctx)
        assertEquals(7, gw.lastIntent!!.hour)
        assertEquals(30, gw.lastIntent!!.minute)

        // Dial requires confirmation before firing
        val dial = launch.execute("""{"intent_action":"dial","phone":"0912345678"}""", ctx)
        assertTrue(dial.contains("Confirmation card"))
        assertEquals(AppControlRiskCategory.PLACE_CALL, gw.confirmations.last().category)

        // Blocked banking app cannot be launched
        val bank = launch.execute("""{"package_or_name":"com.chase.sig.android"}""", ctx)
        assertTrue(bank.contains("Blocked"))

        // List apps excludes authenticator
        val list = ListAppsTool(gw).execute("{}", ctx)
        assertTrue(list.contains("Spotify"))
        assertFalse(list.contains("Authenticator"))

        // Global actions & stop
        assertTrue(GlobalActionTool(gw, guard).execute("""{"action":"back"}""", ctx).contains("Performed"))
        assertTrue(ScrollAppTool(gw, guard).execute("""{"direction":"down"}""", ctx).contains("<untrusted_screen_data"))
        assertEquals("App control stopped.", StopAppControlTool(gw, guard).execute("{}", ctx))
        assertTrue(gw.stopped)
    }
}
