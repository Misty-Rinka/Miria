package io.github.mistyrinka.miria.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.mistyrinka.miria.core.model.MessageRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ConversationSessionTest {
    @get:Rule val temp = TemporaryFolder()

    private class FakeDao : ConversationDao {
        private var tick = 0L
        val conversations = MutableStateFlow<List<ConversationEntity>>(emptyList())
        val messages = MutableStateFlow<List<MessageEntity>>(emptyList())

        override fun observeConversations(): Flow<List<ConversationEntity>> =
            conversations.map { list -> list.sortedByDescending { it.updatedAtMs } }
        override suspend fun listConversations() = observeConversations().first()
        override suspend fun upsertConversation(entity: ConversationEntity) {
            val stamped = entity.copy(updatedAtMs = ++tick)
            conversations.value = conversations.value.filterNot { it.id == entity.id } + stamped
        }
        override suspend fun deleteConversation(id: String) {
            conversations.value = conversations.value.filterNot { it.id == id }
        }
        override fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
            messages.map { list -> list.filter { it.conversationId == conversationId } }
        override suspend fun getMessages(conversationId: String) = observeMessages(conversationId).first()
        override suspend fun insertMessage(entity: MessageEntity) {
            messages.value = messages.value.filterNot { it.id == entity.id } + entity
        }
        override suspend fun deleteMessagesForConversation(conversationId: String) {
            messages.value = messages.value.filterNot { it.conversationId == conversationId }
        }
        override suspend fun getConversation(id: String) = conversations.value.firstOrNull { it.id == id }
        override fun observeAllMessages(): Flow<List<MessageEntity>> = messages
        override suspend fun deleteMessage(conversationId: String, messageId: String) {
            messages.value = messages.value.filterNot { it.conversationId == conversationId && it.id == messageId }
        }
        override suspend fun deleteAllMessages() { messages.value = emptyList() }
        override suspend fun deleteAllConversations() { conversations.value = emptyList() }
    }

    @Test
    fun deletesMessagesAndConversationsAndRestoresLastActiveAfterRestart() = runBlocking {
        val dao = FakeDao()
        val repo = ConversationRepository(dao)
        val file = File(temp.root, "active.preferences_pb")

        val firstJob = SupervisorJob()
        val firstStore = DataStoreActiveConversationStore(
            PreferenceDataStoreFactory.create(
                scope = CoroutineScope(Dispatchers.IO + firstJob),
                produceFile = { file }
            )
        )
        val session = ConversationSession(repo, firstStore)
        assertEquals(LoadedConversation(null), session.restore())

        val first = session.create("First conversation")
        val firstMessage = repo.appendMessage(first, MessageRole.USER, "Hello")
        val reply = repo.appendMessage(first, MessageRole.ASSISTANT, "Hi")
        val second = session.create("Second conversation")
        val secondMessage = repo.appendMessage(second, MessageRole.USER, "Another topic")

        val history = repo.observeHistory().first().first { it.id == first }
        assertEquals("First conversation", history.title)
        assertEquals(2, history.messageCount)
        assertEquals("Hi", history.snippet)

        session.open(first)
        session.deleteMessage(second, firstMessage.id)
        assertEquals(2, repo.getMessages(first).size)

        session.deleteMessage(first, firstMessage.id)
        assertEquals(listOf(reply.id), repo.getMessages(first).map { it.id })
        assertEquals(1, repo.observeHistory().first().first { it.id == first }.messageCount)
        firstJob.cancelAndJoin()

        val secondJob = SupervisorJob()
        try {
            val reopenedStore = DataStoreActiveConversationStore(
                PreferenceDataStoreFactory.create(
                    scope = CoroutineScope(Dispatchers.IO + secondJob),
                    produceFile = { file }
                )
            )
            val restarted = ConversationSession(ConversationRepository(dao), reopenedStore)
            // The first conversation is older than the second, but it was the last one opened.
            assertEquals(second, repo.listConversations().first().id)
            val restored = restarted.restore()
            assertEquals(first, restored.id)
            assertEquals(listOf(reply.id), restored.messages.map { it.id })

            restarted.deleteMessage(first, reply.id)
            assertEquals(LoadedConversation(first), restarted.restore())

            assertNull(restarted.deleteConversation(second, first))
            assertFalse(repo.exists(second))
            assertTrue(repo.getMessages(second).isEmpty())
            assertFalse(dao.messages.value.any { it.id == secondMessage.id })

            val third = restarted.create("Third")
            val thirdMessage = repo.appendMessage(third, MessageRole.USER, "Third message")
            val afterDelete = restarted.deleteConversation(third, third)!!
            assertEquals(first, afterDelete.id)
            assertFalse(repo.exists(third))
            assertFalse(dao.messages.value.any { it.id == thirdMessage.id })

            reopenedStore.setLastActiveConversationId("missing")
            assertEquals(first, restarted.restore().id)
            reopenedStore.setLastActiveConversationId(null)
            assertEquals(first, restarted.restore().id)

            restarted.clearAll()
            assertTrue(repo.listConversations().isEmpty())
            assertTrue(dao.messages.value.isEmpty())
            assertNull(reopenedStore.lastActiveConversationId())
            assertEquals(LoadedConversation(null), restarted.restore())
        } finally {
            secondJob.cancelAndJoin()
        }
    }
}
