package io.github.mistyrinka.miria.core.agent

import io.github.mistyrinka.miria.core.memory.HybridMemoryRetriever
import io.github.mistyrinka.miria.core.memory.MemoryEmbeddingClient
import io.github.mistyrinka.miria.core.memory.MemoryStore
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import io.github.mistyrinka.miria.core.model.ToolDefinition
import io.github.mistyrinka.miria.core.model.ToolRisk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class ToolContext(
    val memoryStorageMode: MemoryStorageMode = MemoryStorageMode.ON_DEVICE,
    val recallLimit: Int = TokenSaverConfig.DEFAULT_RECALL_TOP_K
)

interface MiriaTool {
    val definition: ToolDefinition
    suspend fun execute(argumentsJson: String, context: ToolContext): String
}

class ToolRegistry(tools: List<MiriaTool> = emptyList()) {
    private val map = LinkedHashMap<String, MiriaTool>()

    init {
        tools.forEach { register(it) }
    }

    fun register(tool: MiriaTool) {
        map[tool.definition.name] = tool
    }

    fun definitions(): List<ToolDefinition> = map.values.map { it.definition }

    suspend fun execute(name: String, argumentsJson: String, context: ToolContext): Pair<String, Boolean> {
        val tool = map[name] ?: return "Unknown tool: $name" to true
        return try {
            tool.execute(argumentsJson, context) to false
        } catch (e: Exception) {
            "Tool '$name' failed: ${e.message ?: "error"}" to true
        }
    }
}

class GetTimeTool(
    private val nowProvider: () -> ZonedDateTime = { ZonedDateTime.now() }
) : MiriaTool {
    override val definition = ToolDefinition(
        name = "get_time",
        description = "Returns the user's current local date, time, day of week, and timezone.",
        parametersJsonSchema = """{"type":"object","properties":{},"required":[]}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val now = nowProvider()
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd (EEE) HH:mm:ss z")
        return now.format(fmt)
    }
}

class RememberFactTool(
    private val store: MemoryStore,
    private val embeddingClient: MemoryEmbeddingClient? = null,
    private val onDeviceEmbedder: io.github.mistyrinka.miria.core.memory.OnDeviceSemanticEmbedder = io.github.mistyrinka.miria.core.memory.OnDeviceSemanticEmbedder(),
    private val onRemembered: ((MemoryEntry) -> Unit)? = null
) : MiriaTool {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override val definition = ToolDefinition(
        name = "remember_fact",
        description = "Save an important personal fact, preference, or plan to Miria's long-term memory.",
        parametersJsonSchema = """{"type":"object","properties":{"fact":{"type":"string","description":"The concise fact to remember."},"kind":{"type":"string","enum":["CORE_FACT","PREFERENCE","EVENT","NOTE"]}},"required":["fact"]}""",
        risk = ToolRisk.LOCAL_WRITE
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val obj = json.parseToJsonElement(argumentsJson).jsonObject
        val fact = obj["fact"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (fact.isEmpty()) return "No fact provided."
        val kindStr = obj["kind"]?.jsonPrimitive?.contentOrNull?.uppercase()
        val kind = MemoryKind.entries.firstOrNull { it.name == kindStr } ?: MemoryKind.CORE_FACT
        val nowMs = System.currentTimeMillis()
        val cloudEmb = if (context.memoryStorageMode == MemoryStorageMode.CLOUD_EMBEDDING && embeddingClient != null) {
            embeddingClient.embed(fact)
        } else null
        val emb = cloudEmb ?: onDeviceEmbedder.embed(fact)
        val embModel = if (cloudEmb != null) "cloud-provider" else onDeviceEmbedder.modelId
        val importance = obj["importance"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()?.coerceIn(1, 10) ?: 7
        val candidate = MemoryEntry(
            id = UUID.randomUUID().toString(),
            content = fact,
            kind = kind,
            source = "tool",
            importance = importance,
            createdAtMs = nowMs,
            lastUsedAtMs = nowMs,
            embedding = emb,
            embeddingModel = embModel
        )
        val existing = store.listAll()
        val dup = io.github.mistyrinka.miria.core.memory.MemoryMaintenance.findNearDuplicate(candidate, existing, onDeviceEmbedder)
        val saved = if (dup != null) {
            io.github.mistyrinka.miria.core.memory.MemoryMaintenance.mergeEntries(dup, candidate, nowMs)
        } else {
            candidate
        }
        store.insert(saved)
        onRemembered?.invoke(saved)
        return "Remembered: ${saved.content}"
    }
}

class RecallMemoryTool(
    private val retriever: HybridMemoryRetriever
) : MiriaTool {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override val definition = ToolDefinition(
        name = "recall_memory",
        description = "Search Miria's long-term memory for relevant facts about the user.",
        parametersJsonSchema = """{"type":"object","properties":{"query":{"type":"string","description":"Keywords or topic to search."}},"required":["query"]}""",
        risk = ToolRisk.READ_ONLY
    )

    override suspend fun execute(argumentsJson: String, context: ToolContext): String {
        val obj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (_: Exception) {
            null
        }
        val query = obj?.get("query")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val results = retriever.recall(query, mode = context.memoryStorageMode, limit = context.recallLimit.coerceIn(1, 10))
        if (results.isEmpty()) return "No matching memories found."
        return results.joinToString("\n") { "- [${it.kind.name}] ${it.content}" }
    }
}
