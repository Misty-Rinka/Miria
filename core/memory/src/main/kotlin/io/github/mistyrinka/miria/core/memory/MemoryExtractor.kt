package io.github.mistyrinka.miria.core.memory

import io.github.mistyrinka.miria.core.llm.LlmProvider
import io.github.mistyrinka.miria.core.model.LlmEvent
import io.github.mistyrinka.miria.core.model.LlmMessage
import io.github.mistyrinka.miria.core.model.LlmRequest
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.MessageRole
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

/**
 * Extracts durable user facts from a completed conversation turn using the configured LLM,
 * deduplicates against existing memories, and persists them to [MemoryStore].
 */
class MemoryExtractor(
    private val store: MemoryStore,
    private val embeddingClient: MemoryEmbeddingClient? = null
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun extractAndSave(
        provider: LlmProvider,
        modelName: String,
        userMessage: String,
        assistantReply: String,
        storageMode: MemoryStorageMode = MemoryStorageMode.ON_DEVICE
    ): List<MemoryEntry> {
        if (userMessage.isBlank()) return emptyList()

        val prompt = """
            Extract durable personal facts, preferences, or important plans about the user from this exchange.
            Ignore ephemeral chit-chat. Return ONLY a JSON array of objects with fields:
            [{"content": "short fact", "kind": "CORE_FACT|PREFERENCE|EVENT|NOTE", "importance": 1-10}]
            If nothing is worth remembering, return [].
        """.trimIndent()

        val request = LlmRequest(
            model = modelName,
            systemPrompt = prompt,
            messages = listOf(
                LlmMessage(
                    role = MessageRole.USER,
                    content = "User: $userMessage\nAssistant: $assistantReply"
                )
            ),
            temperature = 0.1,
            maxTokens = 400
        )

        val sb = StringBuilder()
        provider.stream(request).collect { event ->
            if (event is LlmEvent.TextDelta) sb.append(event.text)
        }

        val parsed = parseFactsJson(sb.toString())
        if (parsed.isEmpty()) return emptyList()

        val existingNormalized = store.listAll().map { it.content.trim().lowercase() }.toSet()
        val saved = mutableListOf<MemoryEntry>()
        val now = System.currentTimeMillis()

        for (candidate in parsed) {
            val norm = candidate.content.trim().lowercase()
            if (norm.length < 4 || norm in existingNormalized) continue
            val embedding = if (storageMode == MemoryStorageMode.CLOUD_EMBEDDING && embeddingClient != null) {
                embeddingClient.embed(candidate.content)
            } else {
                null
            }
            val entry = candidate.copy(
                id = UUID.randomUUID().toString(),
                createdAtMs = now,
                embedding = embedding
            )
            store.insert(entry)
            saved.add(entry)
        }
        return saved
    }

    internal fun parseFactsJson(raw: String): List<MemoryEntry> {
        val start = raw.indexOf('[')
        val end = raw.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        val slice = raw.substring(start, end + 1)
        val arr = try {
            json.parseToJsonElement(slice) as? JsonArray
        } catch (_: Exception) {
            null
        } ?: return emptyList()

        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val content = obj["content"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val kindStr = obj["kind"]?.jsonPrimitive?.contentOrNull?.uppercase()
            val kind = MemoryKind.entries.firstOrNull { it.name == kindStr } ?: MemoryKind.CORE_FACT
            val importance = (obj["importance"]?.jsonPrimitive?.intOrNull ?: 5).coerceIn(1, 10)
            MemoryEntry(
                id = "",
                content = content,
                kind = kind,
                source = "auto",
                importance = importance
            )
        }
    }
}
