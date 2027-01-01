package io.github.mistyrinka.miria.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MemoryKind {
    CORE_FACT,
    PREFERENCE,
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
    val embedding: List<Float>? = null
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
