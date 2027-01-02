package io.github.mistyrinka.miria.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Live end-to-end verification against https://github.com/Misty-Rinka/miria-characters.
 * Fetches index.json, downloads and SHA-256 verifies all 5 live packs, installs them
 * locally, and verifies preview PNG bytes load cleanly.
 */
class CharacterStoreLiveE2ETest {

    @Test
    fun fetchLiveIndexDownloadAllFivePacksVerifyChecksumsAndPreviews() = runBlocking {
        val tempRoot = Files.createTempDirectory("miria_store_live_e2e").toFile()
        val cacheDir = File(tempRoot, "cache").apply { mkdirs() }
        val installRoot = File(tempRoot, "installed").apply { mkdirs() }
        try {
            val client = CharacterStoreClient(cacheDir = cacheDir)
            val indexResult = client.fetchIndex(forceRefresh = true)
            assertTrue("Failed to fetch live index.json: ${indexResult.exceptionOrNull()}", indexResult.isSuccess)

            val index = indexResult.getOrThrow()
            val expectedIds = setOf("umi-jelly", "fuku-owl", "ren-fox", "miria", "example-kumo")
            val byId = index.characters.associateBy { it.id }
            for (id in expectedIds) {
                assertNotNull("Missing expected character '$id' in live index.json", byId[id])
            }

            for (id in expectedIds) {
                val entry = byId.getValue(id)
                // 1. Preview download & PNG header verification
                val previewRes = client.fetchPreviewBytes(entry, forceRefresh = true)
                assertTrue("Failed to fetch preview for $id: ${previewRes.exceptionOrNull()}", previewRes.isSuccess)
                val previewBytes = previewRes.getOrThrow()
                assertTrue("Preview for $id is too small (${previewBytes.size} bytes)", previewBytes.size > 64)
                // PNG magic bytes: 89 50 4E 47
                assertEquals("Preview for $id is not PNG (byte 0)", 0x89.toByte(), previewBytes[0])
                assertEquals("Preview for $id is not PNG (byte 1)", 0x50.toByte(), previewBytes[1])
                assertEquals("Preview for $id is not PNG (byte 2)", 0x4E.toByte(), previewBytes[2])
                assertEquals("Preview for $id is not PNG (byte 3)", 0x47.toByte(), previewBytes[3])

                // 2. Full pack download + manifest validation + SHA-256 verification + install
                val installRes = client.downloadAndVerifyPack(entry, installRoot)
                assertTrue("Failed to download/verify pack $id: ${installRes.exceptionOrNull()}", installRes.isSuccess)
                val installed = installRes.getOrThrow()
                assertEquals(id, installed.manifest.id)
                assertEquals(entry.sha256.lowercase(), installed.sha256.lowercase())

                // 3. Installed preview readable from localDirPath
                val localPreview = CharacterStoreClient.readInstalledPreviewBytes(installed)
                assertNotNull("Local installed preview missing for $id", localPreview)
                assertTrue("Local preview empty for $id", (localPreview?.size ?: 0) > 64)
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
