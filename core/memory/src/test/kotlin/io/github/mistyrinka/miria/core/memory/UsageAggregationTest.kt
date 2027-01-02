package io.github.mistyrinka.miria.core.memory

import io.github.mistyrinka.miria.core.model.UsageAggregator
import io.github.mistyrinka.miria.core.model.UsageRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageAggregationTest {
    @Test
    fun aggregatesTodayWeekAllTimeAndBreakdown() {
        val day = UsageAggregator.DAY_MS
        val startOfToday = 1_000_000_000_000L
        val records = listOf(
            UsageRecord("1", startOfToday + 10, "p1", "公司 OpenAI", "gpt-4o-mini", 100, 40, 140, false),
            UsageRecord("2", startOfToday - day, "p1", "公司 OpenAI", "gpt-4o-mini", 50, 10, 60, true),
            UsageRecord("3", startOfToday - 10 * day, "p2", "OpenRouter", "openrouter/auto", 20, 5, 25, false)
        )
        val summary = UsageAggregator.summarize(records, startOfToday)
        assertEquals(140, summary.today.totalTokens)
        assertEquals(1, summary.today.requests)
        assertEquals(200, summary.last7Days.totalTokens)
        assertEquals(2, summary.last7Days.requests)
        assertEquals(1, summary.last7Days.estimatedRequests)
        assertEquals(225, summary.allTime.totalTokens)
        assertEquals(170, summary.allTime.promptTokens)
        assertEquals(55, summary.allTime.completionTokens)
        assertEquals(3, summary.allTime.requests)
        assertEquals("公司 OpenAI", summary.breakdown.first().providerName)
        assertEquals(200, summary.breakdown.first().totals.totalTokens)
    }

    @Test
    fun separatesSummarizationCostAndAggregatesEstimatedTokenSavings() {
        val day = UsageAggregator.DAY_MS
        val startOfToday = 1_000_000_000_000L
        val records = listOf(
            UsageRecord("c1", startOfToday + 100, "p1", "OpenAI", "gpt-4o", 400, 120, 520, false, savedTokens = 1800, requestKind = "CHAT"),
            UsageRecord("s1", startOfToday + 200, "p1", "OpenAI", "gpt-4o-mini", 150, 50, 200, false, savedTokens = 0, requestKind = "SUMMARIZATION"),
            UsageRecord("c2", startOfToday - day, "p1", "OpenAI", "gpt-4o", 500, 100, 600, false, savedTokens = 2200, requestKind = "CHAT")
        )
        val summary = UsageAggregator.summarize(records, startOfToday)
        assertEquals(4000L, summary.estimatedTokensSaved)
        assertEquals(1800L, summary.todayTokensSaved)
        assertEquals(200L, summary.summarizationTotals.totalTokens)
        assertEquals(1, summary.summarizationTotals.requests)
    }
}
