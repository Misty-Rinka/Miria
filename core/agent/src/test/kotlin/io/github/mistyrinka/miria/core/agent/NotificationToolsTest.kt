package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.model.CapturedNotification
import io.github.mistyrinka.miria.core.model.NotificationCategory
import io.github.mistyrinka.miria.core.model.PendingTodoSuggestion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NotificationToolsTest {

    private val zone = ZoneId.of("Asia/Taipei")

    @Test
    fun listAndSummarizeNotificationsSuggestsTodoWithoutAutoCreating() = runBlocking {
        var enabled = false
        var suggested: PendingTodoSuggestion? = null
        val postedMs = ZonedDateTime.of(2027, 1, 2, 10, 15, 0, 0, zone).toInstant().toEpochMilli()
        val items = listOf(
            CapturedNotification(
                id = "n1",
                packageName = "com.shopee.tw",
                appLabel = "Shopee",
                title = "包裹已送達門市",
                body = "請於 1月5日前至超商取貨",
                postedAtMs = postedMs,
                category = NotificationCategory.DELIVERY,
                extractedHint = "[Shopee] 包裹已送達門市"
            ),
            CapturedNotification(
                id = "n2",
                packageName = "com.google.android.gm",
                appLabel = "Gmail",
                title = "設計評審會議資料",
                body = "請查看附件更新",
                postedAtMs = postedMs + 60_000L,
                category = NotificationCategory.EMAIL
            )
        )
        val gw = object : NotificationToolGateway {
            override fun isListenerEnabled() = enabled
            override suspend fun listRecent(appQuery: String?, sinceMs: Long, limit: Int) =
                if (appQuery.isNullOrBlank()) items else items.filter { it.appLabel.contains(appQuery, true) }
            override suspend fun suggestTodoFromNotification(suggestion: PendingTodoSuggestion) {
                suggested = suggestion
            }
        }

        val listTool = ListRecentNotificationsTool(gw, zone)
        val sumTool = SummarizeNotificationsTool(gw, zone)

        assertTrue(listTool.execute("""{}""", ToolContext()).contains("not enabled"))

        enabled = true
        val filtered = listTool.execute("""{"app":"Gmail","since":"today"}""", ToolContext())
        assertTrue(filtered.contains("設計評審會議資料"))

        val summary = sumTool.execute("""{"since":"today"}""", ToolContext())
        assertTrue(summary.contains("Shopee"))
        assertTrue(summary.contains("Gmail"))
        assertNotNull(suggested)
        assertEquals("[Shopee] 包裹已送達門市", suggested!!.title)
    }
}
