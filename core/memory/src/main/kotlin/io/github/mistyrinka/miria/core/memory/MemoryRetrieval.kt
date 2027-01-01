package io.github.mistyrinka.miria.core.memory

import io.github.mistyrinka.miria.core.llm.LlmProviderFactory
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.ProviderConfig
import okhttp3.OkHttpClient
import kotlin.math.sqrt

fun interface MemoryEmbeddingClient {
    suspend fun embed(text: String): List<Float>?
}

class CloudProviderEmbeddingClient(
    private val providerConfigProvider: suspend () -> Pair<ProviderConfig, String>?,
    private val httpClient: OkHttpClient? = null
) : MemoryEmbeddingClient {
    override suspend fun embed(text: String): List<Float>? {
        val (cfg, key) = providerConfigProvider() ?: return null
        return if (httpClient != null) {
            LlmProviderFactory.embedText(cfg, key, text, httpClient)
        } else {
            LlmProviderFactory.embedText(cfg, key, text)
        }
    }
}

object VectorMath {
    fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.isEmpty() || a.size != b.size) return 0f
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            val av = a[i].toDouble()
            val bv = b[i].toDouble()
            dot += av * bv
            normA += av * av
            normB += bv * bv
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom == 0.0) 0f else (dot / denom).toFloat()
    }
}

/**
 * Hybrid memory retriever:
 * - ON_DEVICE mode: uses Room FTS4 / keyword search + importance ranking (zero network calls).
 * - CLOUD_EMBEDDING mode: embeds query via configured provider and blends cosine similarity with keyword hits.
 */
class HybridMemoryRetriever(
    private val store: MemoryStore,
    private val embeddingClient: MemoryEmbeddingClient? = null
) {
    suspend fun recall(
        query: String,
        mode: MemoryStorageMode = MemoryStorageMode.ON_DEVICE,
        limit: Int = 6
    ): List<MemoryEntry> {
        val keywordMatches = store.searchKeyword(query, limit = limit)
        if (mode != MemoryStorageMode.CLOUD_EMBEDDING || embeddingClient == null) {
            return keywordMatches
        }

        val queryVec = embeddingClient.embed(query) ?: return keywordMatches
        val all = store.listAll()
        val keywordIds = keywordMatches.map { it.id }.toSet()

        return all
            .map { entry ->
                val vecScore = entry.embedding?.let { VectorMath.cosineSimilarity(queryVec, it) } ?: 0f
                val kwBonus = if (entry.id in keywordIds) 0.25f else 0f
                val impBonus = (entry.importance.coerceIn(1, 10) / 100f)
                entry to (vecScore + kwBonus + impBonus)
            }
            .filter { it.second > 0.15f }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}
