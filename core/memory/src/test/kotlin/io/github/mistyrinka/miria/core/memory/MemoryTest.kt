package io.github.mistyrinka.miria.core.memory

import io.github.mistyrinka.miria.core.llm.LlmProvider
import io.github.mistyrinka.miria.core.model.ConnectionTestResult
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.ModelCapabilities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryTest {

    @Test
    fun hybridRetrieverSupportsOnDeviceKeywordAndCloudEmbeddings() = runTest {
        val store = InMemoryStore(
            listOf(
                MemoryEntry("m1", "Loves Jeju Island ocean stays", MemoryKind.PREFERENCE, importance = 8, embedding = listOf(1f, 0f, 0f)),
                MemoryEntry("m2", "Writes native Android Kotlin apps", MemoryKind.CORE_FACT, importance = 9, embedding = listOf(0f, 1f, 0f))
            )
        )
        val fakeEmbedder = MemoryEmbeddingClient { q ->
            if (q.contains("island") || q.contains("vacation")) listOf(0.95f, 0.05f, 0f)
            else listOf(0.1f, 0.9f, 0f)
        }
        val retriever = HybridMemoryRetriever(store, fakeEmbedder)

        val onDevice = retriever.recall("Kotlin", mode = MemoryStorageMode.ON_DEVICE)
        assertEquals("m2", onDevice.first().id)

        val cloud = retriever.recall("vacation spot", mode = MemoryStorageMode.CLOUD_EMBEDDING)
        assertEquals("m1", cloud.first().id)
    }

    @Test
    fun extractorParsesJsonAndDeduplicates() = runTest {
        val store = InMemoryStore(
            listOf(MemoryEntry("existing", "User likes Reverse: 1999 art", MemoryKind.PREFERENCE))
        )
        val fakeProvider = object : LlmProvider {
            override val id = "fake"
            override val capabilities = ModelCapabilities()
            override fun stream(request: LlmRequest): Flow<LlmEvent> = flowOf(
                LlmEvent.Started,
                LlmEvent.TextDelta(
                    """[
                        {"content": "User likes Reverse: 1999 art", "kind": "PREFERENCE", "importance": 8},
                        {"content": "User lives in Hong Kong", "kind": "CORE_FACT", "importance": 9}
                    ]"""
                ),
                LlmEvent.Finished()
            )
            override suspend fun testConnection() = ConnectionTestResult(true, "ok")
        }

        val extractor = MemoryExtractor(store)
        val saved = extractor.extractAndSave(
            provider = fakeProvider,
            modelName = "test",
            userMessage = "I live in Hong Kong and love Reverse: 1999 art",
            assistantReply = "Got it!"
        )
        assertEquals(1, saved.size)
        assertEquals("User lives in Hong Kong", saved.first().content)
        assertTrue(store.listAll().any { it.content == "User lives in Hong Kong" })
    }
}
