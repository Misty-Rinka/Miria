package io.github.mistyrinka.miria.core.memory

import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryExportBundle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max

data class MemoryMaintenanceResult(
    val mergedIdsToDelete: List<String>,
    val updatedEntries: List<MemoryEntry>,
    val decayedIdsToDelete: List<String>
)

object MemoryMaintenance {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun findNearDuplicate(
        candidate: MemoryEntry,
        existing: List<MemoryEntry>,
        embedder: OnDeviceSemanticEmbedder = OnDeviceSemanticEmbedder()
    ): MemoryEntry? {
        val candNorm = OnDeviceSemanticEmbedder.normalizeText(candidate.content)
        if (candNorm.isEmpty()) return null
        val candVec = candidate.embedding ?: embedder.embedLocally(candidate.content)
        val candTokens = tokenize(candNorm)

        var bestMatch: MemoryEntry? = null
        var bestScore = 0f

        for (other in existing) {
            if (other.id == candidate.id) continue
            val otherNorm = OnDeviceSemanticEmbedder.normalizeText(other.content)
            if (otherNorm == candNorm) return other

            val otherVec = other.embedding ?: embedder.embedLocally(other.content)
            val cos = if (candVec.size == otherVec.size) VectorMath.cosineSimilarity(candVec, otherVec) else 0f
            val jaccard = tokenJaccard(candTokens, tokenize(otherNorm))
            val score = max(cos, jaccard)
            if ((cos >= 0.86f || jaccard >= 0.72f) && score > bestScore) {
                bestScore = score
                bestMatch = other
            }
        }
        return bestMatch
    }

    fun mergeEntries(existing: MemoryEntry, incoming: MemoryEntry, nowMs: Long): MemoryEntry {
        val richerContent = if (incoming.content.length > existing.content.length + 6) incoming.content else existing.content
        return existing.copy(
            content = richerContent,
            importance = max(existing.importance, incoming.importance).coerceIn(1, 10),
            pinned = existing.pinned || incoming.pinned,
            lastUsedAtMs = max(max(existing.lastUsedAtMs, incoming.lastUsedAtMs), nowMs),
            embedding = incoming.embedding ?: existing.embedding,
            embeddingModel = incoming.embeddingModel ?: existing.embeddingModel,
            sourceConversationId = existing.sourceConversationId ?: incoming.sourceConversationId
        )
    }

    fun dedupeAndDecay(
        entries: List<MemoryEntry>,
        nowMs: Long = System.currentTimeMillis(),
        staleDaysThreshold: Long = 30L,
        pruneDaysThreshold: Long = 90L,
        embedder: OnDeviceSemanticEmbedder = OnDeviceSemanticEmbedder()
    ): MemoryMaintenanceResult {
        val kept = mutableListOf<MemoryEntry>()
        val mergedIds = mutableListOf<String>()
        val updated = mutableMapOf<String, MemoryEntry>()
        val decayedDeleteIds = mutableListOf<String>()

        val sorted = entries.sortedWith(
            compareByDescending<MemoryEntry> { it.pinned }
                .thenByDescending { it.importance }
                .thenByDescending { max(it.lastUsedAtMs, it.createdAtMs) }
        )

        for (entry in sorted) {
            val dup = findNearDuplicate(entry, kept, embedder)
            if (dup != null) {
                val merged = mergeEntries(dup, entry, nowMs)
                val idx = kept.indexOfFirst { it.id == dup.id }
                if (idx >= 0) kept[idx] = merged
                updated[merged.id] = merged
                mergedIds += entry.id
            } else {
                kept += entry
            }
        }

        val staleMs = staleDaysThreshold * DAY_MS
        val pruneMs = pruneDaysThreshold * DAY_MS

        for (entry in kept) {
            if (entry.pinned) continue
            val lastTouch = max(entry.lastUsedAtMs, entry.createdAtMs)
            if (lastTouch <= 0L) continue
            val ageMs = nowMs - lastTouch
            if (ageMs >= pruneMs && entry.importance <= 2) {
                decayedDeleteIds += entry.id
                updated.remove(entry.id)
            } else if (ageMs >= staleMs && entry.importance <= 4 && entry.importance > 1) {
                val decayed = entry.copy(importance = entry.importance - 1)
                updated[decayed.id] = decayed
            }
        }

        return MemoryMaintenanceResult(
            mergedIdsToDelete = mergedIds,
            updatedEntries = updated.values.toList(),
            decayedIdsToDelete = decayedDeleteIds
        )
    }

    private fun tokenize(norm: String): Set<String> {
        val tokens = mutableSetOf<String>()
        norm.split(' ').filter { it.length >= 2 }.forEach { tokens += it }
        val compact = norm.replace(" ", "")
        for (i in 0 until (compact.length - 1)) {
            tokens += compact.substring(i, i + 2)
        }
        return tokens
    }

    private fun tokenJaccard(a: Set<String>, b: Set<String>): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val inter = a.count { it in b }
        val union = a.size + b.size - inter
        return if (union == 0) 0f else inter.toFloat() / union.toFloat()
    }
}

object MemoryJsonCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportJson(entries: List<MemoryEntry>, nowMs: Long = System.currentTimeMillis()): String {
        val clean = entries.map { it.copy(embedding = null) }
        return json.encodeToString(MemoryExportBundle(version = 1, exportedAtMs = nowMs, entries = clean))
    }

    fun importJson(raw: String): List<MemoryEntry> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            json.decodeFromString<MemoryExportBundle>(trimmed).entries
        }.getOrElse {
            runCatching { json.decodeFromString<List<MemoryEntry>>(trimmed) }.getOrDefault(emptyList())
        }.filter { it.content.isNotBlank() }
    }
}
