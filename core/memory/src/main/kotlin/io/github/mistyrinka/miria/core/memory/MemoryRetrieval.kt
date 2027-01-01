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
 * Hybrid memory retriever (v0.10.0):
 * - ON_DEVICE mode: combines on-device multilingual embeddings with Room FTS4 / keyword hits,
 *   importance, pinned boost, and recency (zero network calls).
 * - CLOUD_EMBEDDING mode: embeds query via configured provider (falling back to on-device embeddings
 *   if cloud is unavailable) and blends semantic cosine similarity with FTS/keyword hits.
 */
class HybridMemoryRetriever(
    private val store: MemoryStore,
    private val embeddingClient: MemoryEmbeddingClient? = null,
    private val onDeviceEmbedder: OnDeviceSemanticEmbedder = OnDeviceSemanticEmbedder()
) {
    suspend fun recall(
        query: String,
        mode: MemoryStorageMode = MemoryStorageMode.ON_DEVICE,
        limit: Int = 6,
        nowMs: Long = System.currentTimeMillis()
    ): List<MemoryEntry> {
        val trimmed = query.trim()
        val keywordMatches = store.searchKeyword(trimmed, limit = limit * 2)
        val all = store.listAll()
        if (all.isEmpty()) return emptyList()
        if (trimmed.isEmpty()) {
            return all.sortedWith(
                compareByDescending<MemoryEntry> { it.pinned }
                    .thenByDescending { it.importance }
                    .thenByDescending { maxOf(it.lastUsedAtMs, it.createdAtMs) }
            ).take(limit)
        }

        val cloudVec = if (mode == MemoryStorageMode.CLOUD_EMBEDDING && embeddingClient != null) {
            embeddingClient.embed(trimmed)
        } else null
        val localVec = onDeviceEmbedder.embedLocally(trimmed)
        val keywordIds = keywordMatches.map { it.id }.toSet()

        val ranked = all
            .map { entry ->
                val vecScore = when {
                    cloudVec != null && entry.embedding != null && entry.embedding!!.size == cloudVec.size ->
                        VectorMath.cosineSimilarity(cloudVec, entry.embedding!!)
                    entry.embedding != null && entry.embedding!!.size == localVec.size ->
                        VectorMath.cosineSimilarity(localVec, entry.embedding!!)
                    else ->
                        VectorMath.cosineSimilarity(localVec, onDeviceEmbedder.embedLocally(entry.content))
                }
                val isKw = entry.id in keywordIds
                val kwBonus = if (isKw) 0.28f else 0f
                val impBonus = (entry.importance.coerceIn(1, 10) / 80f)
                val pinBonus = if (entry.pinned) 0.08f else 0f
                val score = if (!isKw && vecScore < 0.08f) 0f else (vecScore * 0.65f) + kwBonus + impBonus + pinBonus
                entry to score
            }
            .filter { (entry, score) -> entry.id in keywordIds || score > 0.18f }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }

        if (ranked.isNotEmpty()) {
            store.markUsed(ranked.map { it.id }, nowMs)
        }
        return ranked
    }
}
