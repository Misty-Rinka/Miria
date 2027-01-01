package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable
import java.net.URLEncoder

@Serializable
enum class BrowserSearchEngine(val displayName: String, val urlTemplate: String) {
    DUCKDUCKGO("DuckDuckGo", "https://html.duckduckgo.com/html/?q=%s"),
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    BING("Bing", "https://www.bing.com/search?q=%s"),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=%s");

    fun buildSearchUrl(query: String): String {
        val encoded = runCatching { URLEncoder.encode(query.trim(), "UTF-8") }.getOrDefault(query.trim())
        return urlTemplate.replace("%s", encoded)
    }
}

@Serializable
enum class BrowserConfirmationStrictness {
    STANDARD,
    STRICT,
    HIGH_RISK_ONLY
}

@Serializable
data class BrowserSettings(
    val enabled: Boolean = true,
    val searchEngine: BrowserSearchEngine = BrowserSearchEngine.DUCKDUCKGO,
    val confirmationStrictness: BrowserConfirmationStrictness = BrowserConfirmationStrictness.STANDARD,
    val maxStepsPerTask: Int = 12,
    val taskTimeoutSeconds: Int = 90
)

@Serializable
enum class BrowserRiskCategory {
    FORM_SUBMIT,
    LOGIN,
    PAYMENT,
    MESSAGE_POST,
    DOWNLOAD
}

@Serializable
data class BrowserElement(
    val id: Int,
    val tag: String,
    val text: String = "",
    val role: String = "",
    val inputType: String = "",
    val href: String = "",
    val isSubmit: Boolean = false
)

@Serializable
data class BrowserPageSnapshot(
    val url: String,
    val title: String,
    val readableText: String,
    val elements: List<BrowserElement> = emptyList(),
    val hasPasswordField: Boolean = false
)

@Serializable
data class BrowserActivityEntry(
    val id: String,
    val conversationId: String,
    val action: String,
    val detail: String,
    val url: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

@Serializable
data class PendingBrowserConfirmation(
    val id: String,
    val category: BrowserRiskCategory,
    val actionLabel: String,
    val url: String,
    val targetDescription: String,
    val toolName: String,
    val argumentsJson: String
)
