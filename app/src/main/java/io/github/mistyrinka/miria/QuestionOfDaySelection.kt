package io.github.mistyrinka.miria

import io.github.mistyrinka.miria.core.memory.MemoryStore
import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind

internal suspend fun saveQuestionPreference(store: MemoryStore, entry: MemoryEntry) {
    store.insert(entry)
}

internal fun submitQuestionOfDay(
    choice: String,
    memoryText: String,
    saveMemory: Boolean,
    close: () -> Unit,
    save: (MemoryEntry) -> Unit,
    send: (String, MemoryEntry?) -> Unit
) {
    val text = choice.trim()
    if (text.isEmpty()) return
    val entry = if (saveMemory) MemoryEntry(
        id = java.util.UUID.randomUUID().toString(),
        content = memoryText,
        kind = MemoryKind.PREFERENCE,
        source = "question_of_day",
        importance = 8,
        createdAtMs = System.currentTimeMillis()
    ) else null
    entry?.let(save)
    close()
    send(text, entry)
}
