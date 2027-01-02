package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.conversationSummaryDataStore by preferencesDataStore(name = "miria_conversation_summaries")

@Serializable
data class ConversationRollingSummary(
    val summary: String = "",
    val summarizedCount: Int = 0,
    val lastSummarizedMessageId: String? = null,
    val updatedAtMs: Long = 0L
)

class ConversationSummaryStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun observe(conversationId: String): Flow<ConversationRollingSummary> {
        val key = stringPreferencesKey("summary_$conversationId")
        return context.conversationSummaryDataStore.data.map { prefs ->
            val raw = prefs[key] ?: return@map ConversationRollingSummary()
            runCatching { json.decodeFromString<ConversationRollingSummary>(raw) }
                .getOrDefault(ConversationRollingSummary())
        }
    }

    suspend fun get(conversationId: String): ConversationRollingSummary {
        val key = stringPreferencesKey("summary_$conversationId")
        val raw = context.conversationSummaryDataStore.data.first()[key] ?: return ConversationRollingSummary()
        return runCatching { json.decodeFromString<ConversationRollingSummary>(raw) }
            .getOrDefault(ConversationRollingSummary())
    }

    suspend fun save(conversationId: String, summary: ConversationRollingSummary) {
        val key = stringPreferencesKey("summary_$conversationId")
        context.conversationSummaryDataStore.edit { prefs ->
            prefs[key] = json.encodeToString(summary)
        }
    }

    suspend fun clear(conversationId: String) {
        val key = stringPreferencesKey("summary_$conversationId")
        context.conversationSummaryDataStore.edit { prefs ->
            prefs.remove(key)
        }
    }
}
