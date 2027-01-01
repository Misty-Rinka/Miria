package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MemoryKind {
    CORE_FACT,
    PREFERENCE,
    PEOPLE,
    EVENT,
    NOTE
}

@Serializable
data class MemoryEntry(
    val id: String,
    val content: String,
    val kind: MemoryKind = MemoryKind.CORE_FACT,
    val source: String = "chat",
    val importance: Int = 5,
    val createdAtMs: Long = 0L,
    val embedding: List<Float>? = null,
    val lastUsedAtMs: Long = 0L,
    val pinned: Boolean = false,
    val sourceConversationId: String? = null,
    val embeddingModel: String? = null
)

@Serializable
data class RememberedFactNotice(
    val memoryId: String,
    val content: String,
    val kind: MemoryKind = MemoryKind.CORE_FACT
)

@Serializable
data class MemoryExportBundle(
    val version: Int = 1,
    val exportedAtMs: Long = 0L,
    val entries: List<MemoryEntry> = emptyList()
)

@Serializable
data class ConversationSummary(
    val id: String,
    val title: String,
    val updatedAtMs: Long
)

@Serializable
data class StoredMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val text: String,
    val createdAtMs: Long,
    val toolSummary: String? = null
)
