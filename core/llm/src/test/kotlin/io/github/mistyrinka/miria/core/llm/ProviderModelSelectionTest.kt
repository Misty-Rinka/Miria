package io.github.mistyrinka.miria.core.llm

import io.github.mistyrinka.miria.core.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ProviderModelSelectionTest {
    @Test fun persistsMultipleModelsAndSupportsLegacyProviders() {
        val json = Json { ignoreUnknownKeys = true }
        val provider = ProviderConfig(
            id = "p1", displayName = "OpenRouter", type = ProviderType.OPENAI_COMPATIBLE,
            modelName = "a", enabledModels = listOf("a", "b", "custom")
        )
        val restored = json.decodeFromString<ProviderConfig>(json.encodeToString(provider))
        assertEquals(provider, restored)

        val legacy = json.decodeFromString<ProviderConfig>(
            """{"id":"old","displayName":"Old","type":"OPENAI_COMPATIBLE","modelName":"legacy-model"}"""
        )
        assertTrue(legacy.enabledModels.isEmpty())
        assertEquals(listOf("legacy-model"), legacy.availableModels())

        val switched = restored.activateModel("custom")
        assertEquals("custom", switched.modelName)
        assertEquals(provider.enabledModels, switched.enabledModels)
        assertEquals(restored, restored.activateModel("unknown"))
    }

    @Test fun togglesFetchedModelsAndAddsCustomModels() {
        var selection = ModelSelection("a", listOf("a"))
        selection = selection.toggle("b").add(" custom ").add("custom")
        assertEquals(listOf("a", "b", "custom"), selection.enabled)
        assertEquals("a", selection.active)

        selection = selection.toggle("a")
        assertEquals("b", selection.active)
        assertEquals(listOf("b", "custom"), selection.enabled)

        selection = selection.toggle("b")
        assertEquals("custom", selection.active)
        assertEquals(selection, selection.toggle("custom"))

        assertEquals(ModelSelection("manual", listOf("b", "manual")),
            ModelSelection(" manual ", listOf("b")).normalized("fallback"))
    }
}
