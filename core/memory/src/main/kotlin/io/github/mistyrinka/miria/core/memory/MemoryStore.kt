package io.github.mistyrinka.miria.core.memory

import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

interface MemoryStore {
    fun observeAll(): Flow<List<MemoryEntry>>
    suspend fun listAll(): List<MemoryEntry>
    suspend fun insert(entry: MemoryEntry)
    suspend fun delete(id: String)
    suspend fun deleteMany(ids: List<String>) {
        ids.forEach { delete(it) }
    }
    suspend fun markUsed(ids: List<String>, nowMs: Long = System.currentTimeMillis()) {}
    suspend fun clearAll()
    suspend fun searchKeyword(query: String, limit: Int = 8): List<MemoryEntry>
}

class InMemoryStore(initial: List<MemoryEntry> = emptyList()) : MemoryStore {
    private val state = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<MemoryEntry>> = state.asStateFlow()

    override suspend fun listAll(): List<MemoryEntry> = state.value

    override suspend fun insert(entry: MemoryEntry) {
        val withId = if (entry.id.isBlank()) entry.copy(id = UUID.randomUUID().toString()) else entry
        state.update { list ->
            val filtered = list.filterNot { it.id == withId.id }
            listOf(withId) + filtered
        }
    }

    override suspend fun delete(id: String) {
        state.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun deleteMany(ids: List<String>) {
        val idSet = ids.toSet()
        state.update { list -> list.filterNot { it.id in idSet } }
    }

    override suspend fun markUsed(ids: List<String>, nowMs: Long) {
        val idSet = ids.toSet()
        state.update { list ->
            list.map { if (it.id in idSet) it.copy(lastUsedAtMs = nowMs) else it }
        }
    }

    override suspend fun clearAll() {
        state.value = emptyList()
    }

    override suspend fun searchKeyword(query: String, limit: Int): List<MemoryEntry> {
        val tokens = query.lowercase()
            .split(Regex("[\\s,.;:!?，。；：！？]+"))
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) {
            return state.value.sortedByDescending { it.importance }.take(limit)
        }
        return state.value
            .mapNotNull { entry ->
                val lower = entry.content.lowercase()
                val hits = tokens.count { lower.contains(it) }
                if (hits > 0) entry to (hits * 10 + entry.importance) else null
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}

fun demoMemoryEntries(): List<MemoryEntry> = listOf(
    MemoryEntry(
        id = "mem_demo_1",
        content = "偏好繁體中文與簡潔有條理的回覆風格。",
        kind = MemoryKind.PREFERENCE,
        source = "onboarding",
        importance = 9,
        createdAtMs = 1_767_200_000_000L,
        lastUsedAtMs = 1_767_260_000_000L,
        pinned = true
    ),
    MemoryEntry(
        id = "mem_demo_2",
        content = "正在規劃濟州島海景住宿行程。",
        kind = MemoryKind.EVENT,
        source = "chat",
        importance = 6,
        createdAtMs = 1_767_220_000_000L,
        lastUsedAtMs = 1_767_250_000_000L
    )
)
