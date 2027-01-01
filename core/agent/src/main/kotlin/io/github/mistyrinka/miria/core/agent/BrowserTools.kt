package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.BrowserConfirmationStrictness
import io.github.mistyrinka.miria.core.model.BrowserElement
import io.github.mistyrinka.miria.core.model.BrowserPageSnapshot
import io.github.mistyrinka.miria.core.model.BrowserRiskCategory
import io.github.mistyrinka.miria.core.model.BrowserSettings
import io.github.mistyrinka.miria.core.model.PendingBrowserConfirmation
import io.github.mistyrinka.miria.core.model.ToolDefinition
import io.github.mistyrinka.miria.core.model.ToolRisk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

interface BrowserToolGateway {
    fun currentSettings(): BrowserSettings
    fun lastSnapshot(): BrowserPageSnapshot?
    suspend fun openUrl(url: String): BrowserPageSnapshot
    suspend fun readPage(): BrowserPageSnapshot
    suspend fun clickElement(elementId: Int): BrowserPageSnapshot
    suspend fun typeIntoElement(elementId: Int, text: String): BrowserPageSnapshot
    suspend fun scroll(direction: String): BrowserPageSnapshot
    suspend fun goBack(): BrowserPageSnapshot
    suspend fun captureScreenshot(): String?
    suspend fun closeBrowser()
    suspend fun handOverForLogin(url: String, reason: String)
    suspend fun requestConfirmation(confirmation: PendingBrowserConfirmation)
    suspend fun recordActivity(action: String, detail: String, url: String)
    fun detectRisk(toolName: String, element: BrowserElement?, url: String, strictness: BrowserConfirmationStrictness): BrowserRiskCategory?
    fun isPassword(element: BrowserElement?): Boolean
    fun wrapUntrusted(snapshot: BrowserPageSnapshot): String
}

class BrowserSessionGuard(
    private val maxStepsProvider: () -> Int = { 12 },
    private val timeoutMsProvider: () -> Long = { 90_000L },
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private var steps = 0
    private var startedAtMs: Long? = null

    fun reset() {
        steps = 0
        startedAtMs = null
    }

    fun checkAndIncrement(): String? {
        val now = clockMs()
        val start = startedAtMs ?: now.also { startedAtMs = it }
        if (now - start > timeoutMsProvider()) {
            return "Browser task timed out after ${timeoutMsProvider() / 1000}s. Summarize what you found so far or ask the user how to proceed."
        }
        val max = maxStepsProvider().coerceIn(3, 30)
        if (steps >= max) {
            return "Browser step limit ($max steps) reached for this task. Summarize what you found so far."
        }
        steps++
        return null
    }
}

private val browserJson = Json { ignoreUnknownKeys = true }

private fun normalizeUrl(raw: String): String {
    val s = raw.trim()
    return if (s.startsWith("http://", true) || s.startsWith("https://", true)) s else "https://$s"
}

class OpenUrlTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "open_url",
        description = "Open a web URL in Miria's in-app browser and return a safe snapshot of the page text and numbered interactive elements.",
        parametersJsonSchema = """{"type":"object","properties":{"url":{"type":"string"}},"required":["url"]}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.currentSettings().enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val url = runCatching { browserJson.parseToJsonElement(argumentsJson).jsonObject["url"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: return "url is required."
        val normalized = normalizeUrl(url)
        gateway.recordActivity("open_url", normalized, normalized)
        val snap = gateway.openUrl(normalized)
        return gateway.wrapUntrusted(snap)
    }
}

class WebSearchBrowserTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "web_search",
        description = "Search the web using the user's configured search engine in Miria's in-app browser and return page results.",
        parametersJsonSchema = """{"type":"object","properties":{"query":{"type":"string"}},"required":["query"]}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val settings = gateway.currentSettings()
        if (!settings.enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val query = runCatching { browserJson.parseToJsonElement(argumentsJson).jsonObject["query"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            ?.trim()?.takeIf { it.isNotBlank() } ?: return "query is required."
        val searchUrl = settings.searchEngine.buildSearchUrl(query)
        gateway.recordActivity("web_search", query, searchUrl)
        val snap = gateway.openUrl(searchUrl)
        return gateway.wrapUntrusted(snap)
    }
}

class ReadPageTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "read_page",
        description = "Read the current browser page's visible text and numbered interactive elements.",
        parametersJsonSchema = """{"type":"object","properties":{}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.currentSettings().enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val snap = gateway.readPage()
        gateway.recordActivity("read_page", snap.title.ifBlank { snap.url }, snap.url)
        return gateway.wrapUntrusted(snap)
    }
}

class ClickElementTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "click",
        description = "Click a numbered interactive element from read_page. Sensitive actions (submitting forms, login, payment, sending messages, downloads) require user confirmation.",
        parametersJsonSchema = """{"type":"object","properties":{"element_id":{"type":"integer"}},"required":["element_id"]}""",
        risk = ToolRisk.EXTERNAL_ACTION
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val settings = gateway.currentSettings()
        if (!settings.enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val elementId = runCatching { browserJson.parseToJsonElement(argumentsJson).jsonObject["element_id"]?.jsonPrimitive?.intOrNull }.getOrNull()
            ?: return "element_id integer is required."
        val snap = gateway.lastSnapshot()
        val element = snap?.elements?.firstOrNull { it.id == elementId }
        val url = snap?.url.orEmpty()
        val risk = gateway.detectRisk("click", element, url, settings.confirmationStrictness)
        if (risk == BrowserRiskCategory.LOGIN) {
            gateway.handOverForLogin(url, element?.text.orEmpty())
            gateway.recordActivity("login_handoff", element?.text ?: "Login required", url)
            return "Login detected. Handed browser control to the user so they can sign in manually."
        }
        if (risk != null) {
            val desc = element?.text?.ifBlank { "<${element.tag}> #$elementId" } ?: "Element #$elementId"
            gateway.requestConfirmation(
                PendingBrowserConfirmation(
                    id = UUID.randomUUID().toString(),
                    category = risk,
                    actionLabel = "Click $desc",
                    url = url,
                    targetDescription = desc,
                    toolName = "click",
                    argumentsJson = argumentsJson
                )
            )
            gateway.recordActivity("blocked_confirmation", "${risk.name}: $desc", url)
            return "Confirmation card shown to user before executing sensitive action (${risk.name}: $desc). Wait for user approval."
        }
        gateway.recordActivity("click", element?.text?.ifBlank { "#$elementId" } ?: "#$elementId", url)
        val after = gateway.clickElement(elementId)
        return gateway.wrapUntrusted(after)
    }
}

class TypeElementTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "type",
        description = "Type text into a numbered input field. Never enters passwords; hands control to the user if a password field is encountered.",
        parametersJsonSchema = """{"type":"object","properties":{"element_id":{"type":"integer"},"text":{"type":"string"}},"required":["element_id","text"]}""",
        risk = ToolRisk.EXTERNAL_ACTION
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val settings = gateway.currentSettings()
        if (!settings.enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val obj = runCatching { browserJson.parseToJsonElement(argumentsJson).jsonObject }.getOrNull()
            ?: return "Invalid arguments."
        val elementId = obj["element_id"]?.jsonPrimitive?.intOrNull ?: return "element_id is required."
        val text = obj["text"]?.jsonPrimitive?.contentOrNull ?: return "text is required."
        val snap = gateway.lastSnapshot()
        val element = snap?.elements?.firstOrNull { it.id == elementId }
        val url = snap?.url.orEmpty()
        if (gateway.isPassword(element)) {
            gateway.handOverForLogin(url, "Password input")
            gateway.recordActivity("password_blocked", "Handed over to user", url)
            return "Blocked: Miria never auto-fills passwords. Control has been handed to the user to enter credentials manually."
        }
        val risk = gateway.detectRisk("type", element, url, settings.confirmationStrictness)
        if (risk == BrowserRiskCategory.PAYMENT || risk == BrowserRiskCategory.MESSAGE_POST) {
            gateway.requestConfirmation(
                PendingBrowserConfirmation(
                    id = UUID.randomUUID().toString(),
                    category = risk,
                    actionLabel = "Type into #${elementId}",
                    url = url,
                    targetDescription = element?.text?.ifBlank { "Input #$elementId" } ?: "Input #$elementId",
                    toolName = "type",
                    argumentsJson = argumentsJson
                )
            )
            return "Confirmation card shown before entering sensitive text (${risk.name})."
        }
        gateway.recordActivity("type", "Field #$elementId", url)
        val after = gateway.typeIntoElement(elementId, text)
        return gateway.wrapUntrusted(after)
    }
}

class ScrollBrowserTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "scroll",
        description = "Scroll the in-app browser page 'down' or 'up'.",
        parametersJsonSchema = """{"type":"object","properties":{"direction":{"type":"string","enum":["down","up"]}}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.currentSettings().enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val dir = runCatching { browserJson.parseToJsonElement(argumentsJson).jsonObject["direction"]?.jsonPrimitive?.contentOrNull }.getOrNull() ?: "down"
        val snap = gateway.scroll(dir)
        gateway.recordActivity("scroll", dir, snap.url)
        return gateway.wrapUntrusted(snap)
    }
}

class BackBrowserTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "back",
        description = "Navigate back one page in Miria's in-app browser.",
        parametersJsonSchema = """{"type":"object","properties":{}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.currentSettings().enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val snap = gateway.goBack()
        gateway.recordActivity("back", snap.url, snap.url)
        return gateway.wrapUntrusted(snap)
    }
}

class ScreenshotBrowserTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "screenshot",
        description = "Capture a screenshot of the current browser viewport (optional, for vision-capable models).",
        parametersJsonSchema = """{"type":"object","properties":{}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        if (!gateway.currentSettings().enabled) return "Agent browsing is disabled in Settings -> Browser."
        guard.checkAndIncrement()?.let { return it }
        val data = gateway.captureScreenshot()
        val url = gateway.lastSnapshot()?.url.orEmpty()
        gateway.recordActivity("screenshot", if (data != null) "captured" else "unavailable", url)
        return if (data != null) "Screenshot captured (base64 length=${data.length}) for $url." else "Screenshot unavailable in current state."
    }
}

class CloseBrowserTool(
    private val gateway: BrowserToolGateway,
    private val guard: BrowserSessionGuard
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "close_browser",
        description = "Close Miria's in-app browser when finished with the browsing task.",
        parametersJsonSchema = """{"type":"object","properties":{}}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        gateway.closeBrowser()
        guard.reset()
        gateway.recordActivity("close_browser", "Closed browser", "")
        return "Browser closed."
    }
}
