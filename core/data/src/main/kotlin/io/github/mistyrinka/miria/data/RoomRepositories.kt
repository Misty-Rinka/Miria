package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.memory.MemoryStore
import io.github.mistyrinka.miria.core.model.ConversationSummary
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MessageRole
import io.github.mistyrinka.miria.core.model.StoredMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

class RoomMemoryStore(private val dao: MemoryDao) : MemoryStore {
    override fun observeAll(): Flow<List<MemoryEntry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun listAll(): List<MemoryEntry> =
        dao.listAll().map { it.toDomain() }

    override suspend fun insert(entry: MemoryEntry) {
        val withId = if (entry.id.isBlank()) entry.copy(id = UUID.randomUUID().toString()) else entry
        dao.insert(withId.toEntity())
    }

    override suspend fun delete(id: String) = dao.deleteById(id)

    override suspend fun deleteMany(ids: List<String>) {
        if (ids.isNotEmpty()) dao.deleteByIds(ids)
    }

    override suspend fun markUsed(ids: List<String>, nowMs: Long) {
        if (ids.isNotEmpty()) dao.markUsed(ids, nowMs)
    }

    override suspend fun clearAll() = dao.clearAll()

    override suspend fun searchKeyword(query: String, limit: Int): List<MemoryEntry> {
        val tokens = query.trim()
            .split(Regex("[\\s,.;:!?，。；：！？'()]+"))
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) {
            return dao.listAll().take(limit).map { it.toDomain() }
        }
        val ftsQuery = tokens.joinToString(" OR ") { "$it*" }
        val ftsResults = try {
            dao.searchFts(ftsQuery, limit).map { it.toDomain() }
        } catch (_: Exception) {
            emptyList()
        }
        if (ftsResults.isNotEmpty()) return ftsResults
        // Fallback substring match for CJK characters without spaces
        val lowerTokens = tokens.map { it.lowercase() }
        return dao.listAll()
            .map { it.toDomain() }
            .filter { m -> lowerTokens.any { m.content.lowercase().contains(it) } }
            .take(limit)
    }

    private fun MemoryEntity.toDomain(): MemoryEntry = MemoryEntry(
        id = id,
        content = content,
        kind = MemoryKind.entries.firstOrNull { it.name == kind } ?: MemoryKind.CORE_FACT,
        source = source,
        importance = importance,
        createdAtMs = createdAtMs,
        embedding = embeddingBlob?.toFloatList(),
        lastUsedAtMs = lastUsedAtMs,
        pinned = pinned,
        sourceConversationId = sourceConversationId,
        embeddingModel = embeddingModel
    )

    private fun MemoryEntry.toEntity(): MemoryEntity = MemoryEntity(
        id = id,
        content = content,
        kind = kind.name,
        source = source,
        importance = importance,
        createdAtMs = if (createdAtMs == 0L) System.currentTimeMillis() else createdAtMs,
        embeddingBlob = embedding?.toByteArray(),
        lastUsedAtMs = lastUsedAtMs,
        pinned = pinned,
        sourceConversationId = sourceConversationId,
        embeddingModel = embeddingModel
    )

    private fun List<Float>.toByteArray(): ByteArray {
        val buf = ByteBuffer.allocate(size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (f in this) buf.putFloat(f)
        return buf.array()
    }

    private fun ByteArray.toFloatList(): List<Float> {
        if (size % 4 != 0) return emptyList()
        val buf = ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)
        return List(size / 4) { buf.getFloat() }
    }
}

class ConversationRepository(private val dao: ConversationDao) {
    fun observeConversations(): Flow<List<ConversationSummary>> =
        dao.observeConversations().map { list ->
            list.map { ConversationSummary(it.id, it.title, it.updatedAtMs) }
        }

    fun observeMessages(conversationId: String): Flow<List<StoredMessage>> =
        dao.observeMessages(conversationId).map { list ->
            list.map {
                StoredMessage(
                    id = it.id,
                    conversationId = it.conversationId,
                    role = MessageRole.entries.firstOrNull { r -> r.name == it.role } ?: MessageRole.USER,
                    text = it.text,
                    createdAtMs = it.createdAtMs,
                    toolSummary = it.toolSummary
                )
            }
        }

    suspend fun listConversations(): List<ConversationSummary> =
        dao.listConversations().map { ConversationSummary(it.id, it.title, it.updatedAtMs) }

    /** Most recently updated conversation that still has at least one stored message. */
    suspend fun latestConversationWithMessages(): String? {
        for (c in dao.listConversations()) {
            if (dao.getMessages(c.id).isNotEmpty()) return c.id
        }
        return null
    }

    suspend fun getMessages(conversationId: String): List<StoredMessage> =
        dao.getMessages(conversationId).map {
            StoredMessage(
                id = it.id,
                conversationId = it.conversationId,
                role = MessageRole.entries.firstOrNull { r -> r.name == it.role } ?: MessageRole.USER,
                text = it.text,
                createdAtMs = it.createdAtMs,
                toolSummary = it.toolSummary
            )
        }

    suspend fun createConversation(title: String = "New chat"): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertConversation(ConversationEntity(id, title, now, now))
        return id
    }

    suspend fun firstConversationId(): String? = dao.firstConversationId()

    suspend fun exists(conversationId: String): Boolean = dao.getConversation(conversationId) != null

    fun observeHistory(): Flow<List<ConversationHistoryItem>> =
        combine(dao.observeConversations(), dao.observeAllMessages()) { conversations, messages ->
            val grouped = messages.groupBy { it.conversationId }
            conversations.map { c ->
                val msgs = grouped[c.id].orEmpty()
                val firstUser = msgs.firstOrNull { it.role == MessageRole.USER.name }?.text
                val title = if ((c.title == "New chat" || c.title == "Miria chat" || c.title.isBlank()) &&
                    !firstUser.isNullOrBlank()) firstUser.take(36) else c.title
                ConversationHistoryItem(
                    id = c.id,
                    title = title,
                    snippet = msgs.lastOrNull()?.text.orEmpty(),
                    messageCount = msgs.size,
                    updatedAtMs = c.updatedAtMs
                )
            }
        }

    suspend fun appendMessage(
        conversationId: String,
        role: MessageRole,
        text: String,
        toolSummary: String? = null,
        id: String = UUID.randomUUID().toString()
    ): StoredMessage {
        val existing = checkNotNull(dao.getConversation(conversationId)) { "Conversation no longer exists" }
        val now = System.currentTimeMillis()
        val msg = MessageEntity(
            id = id,
            conversationId = conversationId,
            role = role.name,
            text = text,
            toolSummary = toolSummary,
            createdAtMs = now
        )
        dao.insertMessage(msg)
        val title = if (role == MessageRole.USER && (existing.title == "New chat" || existing.title.isBlank())) {
            text.take(36)
        } else {
            existing.title
        }
        dao.upsertConversation(existing.copy(title = title, updatedAtMs = now))
        return StoredMessage(msg.id, conversationId, role, text, now, toolSummary)
    }

    suspend fun deleteMessage(conversationId: String, messageId: String) {
        dao.deleteMessage(conversationId, messageId)
    }

    suspend fun deleteConversation(conversationId: String) {
        dao.deleteConversationAndMessages(conversationId)
    }

    suspend fun clearAllConversations() {
        dao.clearAllConversations()
    }

    suspend fun clearConversation(conversationId: String) {
        dao.deleteMessagesForConversation(conversationId)
    }
}

data class ConversationHistoryItem(
    val id: String,
    val title: String,
    val snippet: String,
    val messageCount: Int,
    val updatedAtMs: Long
)
