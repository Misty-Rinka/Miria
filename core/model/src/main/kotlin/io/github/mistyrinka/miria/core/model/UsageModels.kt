package io.github.mistyrinka.miria.core.model

const val USAGE_KIND_CHAT = "CHAT"
const val USAGE_KIND_SUMMARIZATION = "SUMMARIZATION"

data class UsageRecord(
    val id: String,
    val timestampMs: Long,
    val providerId: String,
    val providerName: String,
    val model: String,
    val promptTokens: Int,
    val completionTokens: Int,
    val totalTokens: Int,
    val estimated: Boolean,
    val savedTokens: Int = 0,
    val requestKind: String = USAGE_KIND_CHAT
)

data class UsageTotals(
    val promptTokens: Long = 0,
    val completionTokens: Long = 0,
    val totalTokens: Long = 0,
    val requests: Int = 0,
    val estimatedRequests: Int = 0
)

data class UsageBreakdownRow(
    val providerName: String,
    val model: String,
    val totals: UsageTotals
)

data class UsageSummary(
    val today: UsageTotals = UsageTotals(),
    val last7Days: UsageTotals = UsageTotals(),
    val allTime: UsageTotals = UsageTotals(),
    val breakdown: List<UsageBreakdownRow> = emptyList(),
    val estimatedTokensSaved: Long = 0,
    val todayTokensSaved: Long = 0,
    val summarizationTotals: UsageTotals = UsageTotals()
)

object UsageAggregator {
    const val DAY_MS: Long = 24L * 60L * 60L * 1000L

    fun totals(records: List<UsageRecord>): UsageTotals = UsageTotals(
        promptTokens = records.sumOf { it.promptTokens.toLong() },
        completionTokens = records.sumOf { it.completionTokens.toLong() },
        totalTokens = records.sumOf { it.totalTokens.toLong() },
        requests = records.size,
        estimatedRequests = records.count { it.estimated }
    )

    /**
     * @param startOfTodayMs local midnight of the current day, in epoch millis.
     */
    fun summarize(records: List<UsageRecord>, startOfTodayMs: Long): UsageSummary {
        val weekStart = startOfTodayMs - 6 * DAY_MS
        val breakdown = records
            .groupBy { it.providerName to it.model }
            .map { (key, list) -> UsageBreakdownRow(key.first, key.second, totals(list)) }
            .sortedByDescending { it.totals.totalTokens }
        val summarizationRecords = records.filter { it.requestKind == USAGE_KIND_SUMMARIZATION }
        return UsageSummary(
            today = totals(records.filter { it.timestampMs >= startOfTodayMs }),
            last7Days = totals(records.filter { it.timestampMs >= weekStart }),
            allTime = totals(records),
            breakdown = breakdown,
            estimatedTokensSaved = records.sumOf { it.savedTokens.coerceAtLeast(0).toLong() },
            todayTokensSaved = records.filter { it.timestampMs >= startOfTodayMs }
                .sumOf { it.savedTokens.coerceAtLeast(0).toLong() },
            summarizationTotals = totals(summarizationRecords)
        )
    }
}

/** Preset links to provider billing / usage dashboards. */
object ProviderDashboards {
    fun billingUrl(config: ProviderConfig): String {
        if (config.billingUrl.isNotBlank()) return config.billingUrl.trim()
        val base = config.baseUrl.lowercase()
        return when {
            base.contains("openrouter.ai") -> "https://openrouter.ai/settings/credits"
            base.contains("deepseek.com") -> "https://platform.deepseek.com/usage"
            config.type == ProviderType.ANTHROPIC -> "https://console.anthropic.com/settings/billing"
            config.type == ProviderType.GEMINI -> "https://aistudio.google.com/usage"
            base.contains("api.openai.com") -> "https://platform.openai.com/usage"
            else -> ""
        }
    }

    /** Official page where the user can create an API key for this endpoint. */
    fun apiKeyConsoleUrl(type: ProviderType, baseUrl: String): String {
        val base = baseUrl.lowercase()
        return when {
            base.contains("openrouter.ai") -> "https://openrouter.ai/settings/keys"
            base.contains("deepseek.com") -> "https://platform.deepseek.com/api_keys"
            type == ProviderType.ANTHROPIC -> "https://console.anthropic.com/settings/keys"
            type == ProviderType.GEMINI -> "https://aistudio.google.com/apikey"
            base.contains("api.openai.com") -> "https://platform.openai.com/api-keys"
            else -> ""
        }
    }
}
