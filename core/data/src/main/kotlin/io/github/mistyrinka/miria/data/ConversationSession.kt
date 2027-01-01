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
    suspend fun mainConversationId(): String?
    suspend fun setMainConversationId(id: String)
}

class DataStoreActiveConversationStore(
    private val store: DataStore<Preferences>
) : ActiveConversationStore {
    private val key = stringPreferencesKey("lastActiveConversationId")
    private val mainKey = stringPreferencesKey("mainConversationId")

    override suspend fun mainConversationId(): String? = store.data.first()[mainKey]

    override suspend fun setMainConversationId(id: String) {
        store.edit { it[mainKey] = id }
    }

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
    /** Persist the earliest existing conversation as Main chat, or create it for a new user. */
    suspend fun ensureMain(): String {
        val saved = active.mainConversationId()
        if (saved != null && repository.exists(saved)) return saved
        val first = repository.firstConversationId()
        val id = first ?: repository.createConversation("Main chat")
        active.setMainConversationId(id)
        return id
    }

    suspend fun restore(createMainForDemo: Boolean = false): LoadedConversation {
        if (createMainForDemo && repository.listConversations().isEmpty()) {
            return LoadedConversation(null)
        }
        val main = ensureMain()
        val savedId = active.lastActiveConversationId()
        val id = if (savedId != null && repository.exists(savedId)) savedId else main
        val messages = repository.getMessages(id)
        if (id != savedId) active.setLastActiveConversationId(id)
        return LoadedConversation(id, messages)
    }

    suspend fun openMain(): LoadedConversation = checkNotNull(open(ensureMain()))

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
        ensureMain()
        val id = repository.createConversation(title)
        active.setLastActiveConversationId(id)
        return id
    }

    suspend fun deleteMessage(conversationId: String, messageId: String) {
        repository.deleteMessage(conversationId, messageId)
    }

    /** Deleting the active side chat returns to Main chat. Main chat cannot be deleted. */
    suspend fun deleteConversation(id: String, currentId: String?): LoadedConversation? {
        val main = ensureMain()
        check(id != main) { "Main chat cannot be deleted" }
        repository.deleteConversation(id)
        val saved = active.lastActiveConversationId()
        if (id == currentId || (currentId == null && id == saved)) {
            return open(main)
        }
        if (saved == id) active.setLastActiveConversationId(main)
        return null
    }

    /** Deletes only side chats and preserves Main chat and its messages. */
    suspend fun clearAll(): LoadedConversation {
        val main = ensureMain()
        for (conversation in repository.listConversations()) {
            if (conversation.id != main) repository.deleteConversation(conversation.id)
        }
        return checkNotNull(open(main))
    }
}
