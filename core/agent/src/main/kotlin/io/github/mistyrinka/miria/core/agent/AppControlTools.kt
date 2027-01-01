package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.AppControlRiskCategory
import io.github.mistyrinka.miria.core.model.AppControlSettings
import io.github.mistyrinka.miria.core.model.AppIntentAction
import io.github.mistyrinka.miria.core.model.AppIntentSpec
import io.github.mistyrinka.miria.core.model.ControllableAppInfo
import io.github.mistyrinka.miria.core.model.PendingAppControlConfirmation
import io.github.mistyrinka.miria.core.model.ScreenSnapshot
import io.github.mistyrinka.miria.core.model.ToolDefinition
import io.github.mistyrinka.miria.core.model.ToolRisk
import io.github.mistyrinka.miria.core.model.UiNodeElement
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

interface AppControlToolGateway {
    fun isFlavorSupported(): Boolean
    fun isServiceConnected(): Boolean
    fun currentSettings(): AppControlSettings
    fun listControllableApps(): List<ControllableAppInfo>
    fun isBlockedPackage(packageName: String): Boolean
    fun isAllowedPackage(packageName: String): Boolean
    fun buildIntent(action: AppIntentAction, query: String, phone: String, hour: Int?, minute: Int?, durationSeconds: Int?, label: String): AppIntentSpec
    suspend fun launchIntent(spec: AppIntentSpec): String
    suspend fun launchApp(packageOrName: String): String
    suspend fun readScreen(): ScreenSnapshot
    fun lastSnapshot(): ScreenSnapshot?
    fun serializeSnapshot(snapshot: ScreenSnapshot): String
    fun detectRisk(toolName: String, node: UiNodeElement?, packageName: String): AppControlRiskCategory?
    suspend fun tapElement(elementId: Int): ScreenSnapshot
    suspend fun typeIntoElement(elementId: Int, text: String): ScreenSnapshot
    suspend fun scroll(direction: String): ScreenSnapshot
    suspend fun performGlobalAction(action: String): Boolean
    suspend fun stopControl()
    suspend fun requestConfirmation(confirmation: PendingAppControlConfirmation)
    suspend fun recordActivity(action: String, detail: String, target: String)
}

private val appJson = Json { ignoreUnknownKeys = true }

class ListAppsTool(
    private val gateway: AppControlToolGateway
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "list_apps",
        description = "List apps currently allowed for Miria app control (banking, wallet, authenticator, and password manager apps are always excluded).",
        parametersJsonSchema = """{"type":"object","properties":{}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val apps = gateway.listControllableApps().filter { !gateway.isBlockedPackage(it.packageName) }
        val allowed = gateway.currentSettings().allowedPackages
        if (apps.isEmpty()) return "No apps are currently in the allowlist. Ask the user to enable apps in Settings -> App Control."
        return apps.joinToString("\n") { app ->
            val mark = if (allowed.contains(app.packageName)) "[allowed]" else "[not allowed]"
            "$mark ${app.label} (${app.packageName})"
        }
    }
}

class LaunchAppTool(
    private val gateway: AppControlToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "launch_app",
        description = "Launch an allowed app by package/name OR fire a direct Android Intent (preferred over UI automation): dial, maps_search, share_text, set_alarm, set_timer.",
        parametersJsonSchema = """{"type":"object","properties":{"package_or_name":{"type":"string"},"intent_action":{"type":"string","enum":["dial","maps_search","share_text","set_alarm","set_timer"]},"query":{"type":"string"},"phone":{"type":"string"},"hour":{"type":"integer"},"minute":{"type":"integer"},"duration_seconds":{"type":"integer"},"label":{"type":"string"}}}""",
        risk = ToolRisk.EXTERNAL_ACTION
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        guard.checkAndIncrement()?.let { return it }
        val obj = runCatching { appJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull() ?: return "Invalid arguments."
        val intentStr = obj["intent_action"]?.jsonPrimitive?.contentOrNull?.uppercase()
        if (!intentStr.isNullOrBlank()) {
            val action = runCatching { AppIntentAction.valueOf(intentStr) }.getOrNull()
                ?: return "Unknown intent_action: $intentStr"
            val phone = obj["phone"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val query = obj["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val hour = obj["hour"]?.jsonPrimitive?.intOrNull
            val minute = obj["minute"]?.jsonPrimitive?.intOrNull
            val dur = obj["duration_seconds"]?.jsonPrimitive?.intOrNull
            val label = obj["label"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (action == AppIntentAction.DIAL) {
                gateway.requestConfirmation(
                    PendingAppControlConfirmation(
                        id = UUID.randomUUID().toString(),
                        category = AppControlRiskCategory.PLACE_CALL,
                        packageName = "android.intent.action.DIAL",
                        targetDescription = "Open dialer for $phone",
                        toolName = "launch_app",
                        argumentsJson = argumentsJson
                    )
                )
                gateway.recordActivity("confirm_required", "DIAL $phone", "tel:$phone")
                return "Confirmation card shown before opening dialer for $phone."
            }
            val spec = gateway.buildIntent(action, query, phone, hour, minute, dur, label)
            gateway.recordActivity("intent_${action.name.lowercase()}", query.ifBlank { label.ifBlank { spec.uri } }, spec.uri)
            return gateway.launchIntent(spec)
        }
        val target = obj["package_or_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (target.isBlank()) return "Provide either intent_action or package_or_name."
        if (gateway.isBlockedPackage(target)) {
            return "Blocked: Banking, wallet, authenticator, and password manager apps cannot be controlled by Miria."
        }
        gateway.recordActivity("launch_app", target, target)
        return gateway.launchApp(target)
    }
}

class ReadScreenTool(
    private val gateway: AppControlToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "read_screen",
        description = "Read the active app's accessibility node tree as a compact numbered list of interactive elements. Respects allowlist, FLAG_SECURE, and never reads passwords.",
        parametersJsonSchema = """{"type":"object","properties":{}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.isFlavorSupported()) return "App control is unavailable in the Google Play build."
        if (!gateway.isServiceConnected()) return "Miria Accessibility Service is not enabled. Direct the user to Settings -> App Control."
        guard.checkAndIncrement()?.let { return it }
        val snap = gateway.readScreen()
        if (snap.isSecureWindow) return gateway.serializeSnapshot(snap)
        if (!gateway.isAllowedPackage(snap.packageName)) {
            return "Blocked: ${snap.packageName} is not in the user's App Control allowlist (or is a protected app)."
        }
        gateway.recordActivity("read_screen", snap.windowTitle.ifBlank { snap.packageName }, snap.packageName)
        return gateway.serializeSnapshot(snap)
    }
}

class TapElementTool(
    private val gateway: AppControlToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "tap",
        description = "Tap a numbered UI element from read_screen. Sensitive actions (send, post, pay, delete, settings, call) require user confirmation.",
        parametersJsonSchema = """{"type":"object","properties":{"element_id":{"type":"integer"}},"required":["element_id"]}""",
        risk = ToolRisk.EXTERNAL_ACTION
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.isFlavorSupported() || !gateway.isServiceConnected()) return "Accessibility Service is not active."
        guard.checkAndIncrement()?.let { return it }
        val id = runCatching { appJson.parseToJsonElement(argumentsJson).jsonObject["element_id"]?.jsonPrimitive?.intOrNull }.getOrNull()
            ?: return "element_id integer is required."
        val snap = gateway.lastSnapshot() ?: return "Call read_screen first."
        if (!gateway.isAllowedPackage(snap.packageName)) return "Blocked: ${snap.packageName} is not allowed."
        val node = snap.elements.firstOrNull { it.id == id }
        val risk = gateway.detectRisk("tap", node, snap.packageName)
        if (risk != null) {
            val desc = node?.text?.ifBlank { node.contentDescription }?.ifBlank { "Element #$id" } ?: "Element #$id"
            gateway.requestConfirmation(
                PendingAppControlConfirmation(
                    id = UUID.randomUUID().toString(),
                    category = risk,
                    packageName = snap.packageName,
                    targetDescription = desc,
                    toolName = "tap",
                    argumentsJson = argumentsJson
                )
            )
            gateway.recordActivity("blocked_confirmation", "${risk.name}: $desc", snap.packageName)
            return "Confirmation card shown before executing sensitive action (${risk.name}: $desc). Wait for user approval."
        }
        gateway.recordActivity("tap", node?.text?.ifBlank { "#$id" } ?: "#$id", snap.packageName)
        return gateway.serializeSnapshot(gateway.tapElement(id))
    }
}

class TypeInAppTool(
    private val gateway: AppControlToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "type_in_app",
        description = "Type text into a numbered editable field in an allowed app. Never types into password fields.",
        parametersJsonSchema = """{"type":"object","properties":{"element_id":{"type":"integer"},"text":{"type":"string"}},"required":["element_id","text"]}""",
        risk = ToolRisk.EXTERNAL_ACTION
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.isFlavorSupported() || !gateway.isServiceConnected()) return "Accessibility Service is not active."
        guard.checkAndIncrement()?.let { return it }
        val obj = runCatching { appJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull() ?: return "Invalid arguments."
        val id = obj["element_id"]?.jsonPrimitive?.intOrNull ?: return "element_id is required."
        val text = obj["text"]?.jsonPrimitive?.contentOrNull ?: return "text is required."
        val snap = gateway.lastSnapshot() ?: return "Call read_screen first."
        if (!gateway.isAllowedPackage(snap.packageName)) return "Blocked: ${snap.packageName} is not allowed."
        val node = snap.elements.firstOrNull { it.id == id }
        if (node?.isPassword == true) {
            gateway.recordActivity("password_blocked", "Refused typing into password field", snap.packageName)
            return "Blocked: Miria never reads or types into password fields."
        }
        gateway.recordActivity("type_in_app", "Field #$id", snap.packageName)
        return gateway.serializeSnapshot(gateway.typeIntoElement(id, text))
    }
}

class ScrollAppTool(
    private val gateway: AppControlToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "scroll_app",
        description = "Scroll the active allowed app 'down' or 'up'.",
        parametersJsonSchema = """{"type":"object","properties":{"direction":{"type":"string","enum":["down","up"]}}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.isFlavorSupported() || !gateway.isServiceConnected()) return "Accessibility Service is not active."
        guard.checkAndIncrement()?.let { return it }
        val dir = runCatching { appJson.parseToJsonElement(argumentsJson).jsonObject["direction"]?.jsonPrimitive?.contentOrNull }.getOrNull() ?: "down"
        val snap = gateway.scroll(dir)
        gateway.recordActivity("scroll_app", dir, snap.packageName)
        return gateway.serializeSnapshot(snap)
    }
}

class GlobalActionTool(
    private val gateway: AppControlToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "global_action",
        description = "Perform a global Android navigation action: back, home, recents, or notifications.",
        parametersJsonSchema = """{"type":"object","properties":{"action":{"type":"string","enum":["back","home","recents","notifications"]}},"required":["action"]}""",
        risk = ToolRisk.EXTERNAL_ACTION
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.isFlavorSupported() || !gateway.isServiceConnected()) return "Accessibility Service is not active."
        guard.checkAndIncrement()?.let { return it }
        val action = runCatching { appJson.parseToJsonElement(argumentsJson).jsonObject["action"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            ?.lowercase() ?: return "action is required."
        if (action !in setOf("back", "home", "recents", "notifications")) return "Unsupported global action: $action"
        val ok = gateway.performGlobalAction(action)
        gateway.recordActivity("global_action", action, "")
        return if (ok) "Performed global action: $action" else "Failed to perform global action: $action"
    }
}

class StopAppControlTool(
    private val gateway: AppControlToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "stop_app_control",
        description = "Stop controlling other apps and dismiss the floating overlay indicator.",
        parametersJsonSchema = """{"type":"object","properties":{}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        gateway.stopControl()
        guard.reset()
        gateway.recordActivity("stop_app_control", "Stopped app control", "")
        return "App control stopped."
    }
}
