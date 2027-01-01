package io.github.mistyrinka.miria.core.memory

import io.github.mistyrinka.miria.core.model.MemoryEntry
import io.github.mistyrinka.miria.core.model.MemoryKind
import io.github.mistyrinka.miria.core.model.MemoryStorageMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryUpgradeTest {

    @Test
    fun onDeviceEmbedderProducesSimilarVectorsForRelatedMultilingualText() {
        val embedder = OnDeviceSemanticEmbedder()
        val a = embedder.embedLocally("喜歡烏龍茶和日式綠茶")
        val b = embedder.embedLocally("很喜歡喝烏龍茶與綠茶")
        val c = embedder.embedLocally("下週三台北飛東京羽田航班")

        assertEquals(128, a.size)
        val simRelated = VectorMath.cosineSimilarity(a, b)
        val simUnrelated = VectorMath.cosineSimilarity(a, c)
        assertTrue("Related similarity ($simRelated) should exceed unrelated ($simUnrelated)", simRelated > simUnrelated + 0.25f)
    }

    @Test
    fun hybridRetrieverCombinesSemanticAndKeywordAndMarksUsed() = runBlocking {
        val store = InMemoryStore(
            listOf(
                MemoryEntry(id = "m1", content = "最喜歡喝高山烏龍茶", kind = MemoryKind.PREFERENCE, importance = 8, createdAtMs = 1000L),
                MemoryEntry(id = "m2", content = "妹妹的名字是小安，生日在五月十二日", kind = MemoryKind.PEOPLE, importance = 9, pinned = true, createdAtMs = 2000L),
                MemoryEntry(id = "m3", content = "上次去台南吃了牛肉湯", kind = MemoryKind.EVENT, importance = 4, createdAtMs = 3000L)
            )
        )
        val retriever = HybridMemoryRetriever(store)
        val results = retriever.recall("烏龍茶飲料", mode = MemoryStorageMode.ON_DEVICE, limit = 3, nowMs = 99999L)
        assertTrue(results.isNotEmpty())
        assertEquals("m1", results.first().id)

        val updated = store.listAll().first { it.id == "m1" }
        assertEquals(99999L, updated.lastUsedAtMs)
    }

    @Test
    fun maintenanceDeduplicatesNearDuplicatesAndDecaysStaleLowImportanceOnly() {
        val now = 200L * 24L * 60L * 60L * 1000L
        val day = 24L * 60L * 60L * 1000L
        val entries = listOf(
            MemoryEntry(id = "d1", content = "喜歡繁體中文回覆", kind = MemoryKind.PREFERENCE, importance = 8, createdAtMs = now - 2 * day),
            MemoryEntry(id = "d2", content = "喜歡繁體中文回覆！", kind = MemoryKind.PREFERENCE, importance = 6, createdAtMs = now - 1 * day),
            MemoryEntry(id = "stale_low", content = "某天路過便利商店買了一瓶水", kind = MemoryKind.NOTE, importance = 2, createdAtMs = now - 100 * day),
            MemoryEntry(id = "stale_mid", content = "偶爾週末會去河濱慢跑", kind = MemoryKind.NOTE, importance = 4, createdAtMs = now - 45 * day),
            MemoryEntry(id = "pinned_old", content = "對花生嚴重過敏", kind = MemoryKind.CORE_FACT, importance = 2, pinned = true, createdAtMs = now - 150 * day)
        )

        val result = MemoryMaintenance.dedupeAndDecay(entries, nowMs = now)
        assertTrue(result.mergedIdsToDelete.contains("d2"))
        assertTrue(result.decayedIdsToDelete.contains("stale_low"))
        assertTrue("Pinned items must never be pruned", !result.decayedIdsToDelete.contains("pinned_old"))
        val decayedMid = result.updatedEntries.firstOrNull { it.id == "stale_mid" }
        assertNotNull(decayedMid)
        assertEquals(3, decayedMid!!.importance)
    }

    @Test
    fun jsonExportAndImportRoundTripsCleanly() {
        val items = listOf(
            MemoryEntry(id = "e1", content = "James 喜歡 Reverse: 1999 插畫", kind = MemoryKind.PREFERENCE, importance = 9, pinned = true, createdAtMs = 1234L),
            MemoryEntry(id = "e2", content = "專案網站 hosted 在 grapisuni.vc.ci", kind = MemoryKind.CORE_FACT, importance = 7, createdAtMs = 5678L)
        )
        val raw = MemoryJsonCodec.exportJson(items, nowMs = 9000L)
        val restored = MemoryJsonCodec.importJson(raw)
        assertEquals(2, restored.size)
        assertEquals("e1", restored[0].id)
        assertEquals(true, restored[0].pinned)
        assertEquals(MemoryKind.CORE_FACT, restored[1].kind)
    }
}
