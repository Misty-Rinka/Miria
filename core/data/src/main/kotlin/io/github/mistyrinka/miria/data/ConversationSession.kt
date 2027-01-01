package io.github.mistyrinka.miria.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.mistyrinka.miria.core.model.StoredMessage
import kotlinx.coroutines.flow.first

interface ActiveConversationStore {
    suspend fun lastActiveConversationId(): String?
    suspend fun setLastActiveConversationId(id: String?)
}

class DataStoreActiveConversationStore(
    private val store: DataStore<Preferences>
) : ActiveConversationStore {
    private val key = stringPreferencesKey("lastActiveConversationId")

    override suspend fun lastActiveConversationId(): String? = store.data.first()[key]

    override suspend fun setLastActiveConversationId(id: String?) {
        store.edit { prefs ->
            if (id == null) prefs.remove(key) else prefs[key] = id
        }
    }
}

data class LoadedConversation(
    val id: String?,
    val messages: List<StoredMessage> = emptyList()
)

class ConversationSession(
    private val repository: ConversationRepository,
    private val active: ActiveConversationStore
) {
    suspend fun restore(): LoadedConversation {
        val savedId = active.lastActiveConversationId()
        val conversations = repository.listConversations()
        val id = conversations.firstOrNull { it.id == savedId }?.id
            ?: conversations.firstOrNull()?.id
        val messages = if (id != null) repository.getMessages(id) else emptyList()
        if (id != savedId) active.setLastActiveConversationId(id)
        return LoadedConversation(id, messages)
    }

    suspend fun markActive(id: String) {
        active.setLastActiveConversationId(id)
    }

    suspend fun open(id: String): LoadedConversation? {
        if (!repository.exists(id)) return null
        val messages = repository.getMessages(id)
        active.setLastActiveConversationId(id)
        return LoadedConversation(id, messages)
    }

    suspend fun create(title: String = "New chat"): String {
        val id = repository.createConversation(title)
        active.setLastActiveConversationId(id)
        return id
    }

    suspend fun deleteMessage(conversationId: String, messageId: String) {
        repository.deleteMessage(conversationId, messageId)
    }

    /** Returns the replacement conversation only when the active conversation was deleted. */
    suspend fun deleteConversation(id: String, currentId: String?): LoadedConversation? {
        repository.deleteConversation(id)
        val saved = active.lastActiveConversationId()
        if (id == currentId || (currentId == null && id == saved)) {
            val next = repository.listConversations().firstOrNull()
            if (next != null) return open(next.id)
            active.setLastActiveConversationId(null)
            return LoadedConversation(null)
        }
        if (saved == id) active.setLastActiveConversationId(currentId)
        return null
    }

    suspend fun clearAll(): LoadedConversation {
        repository.clearAllConversations()
        active.setLastActiveConversationId(null)
        return LoadedConversation(null)
    }
}
