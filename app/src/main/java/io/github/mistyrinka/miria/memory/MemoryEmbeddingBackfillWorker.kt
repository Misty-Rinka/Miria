package io.github.mistyrinka.miria.memory

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.mistyrinka.miria.core.memory.MemoryMaintenance
import io.github.mistyrinka.miria.core.memory.OnDeviceSemanticEmbedder
import io.github.mistyrinka.miria.data.MiriaDatabase
import io.github.mistyrinka.miria.data.RoomMemoryStore

/**
 * Background WorkManager job that backfills on-device semantic embeddings for existing memories
 * and runs periodic near-duplicate merging & stale low-importance decay.
 */
class MemoryEmbeddingBackfillWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = MiriaDatabase.getInstance(applicationContext)
        val store = RoomMemoryStore(db.memoryDao())
        val embedder = OnDeviceSemanticEmbedder()
        val all = store.listAll()
        if (all.isEmpty()) return Result.success()

        // 1. Backfill missing embeddings locally
        for (entry in all) {
            if (entry.embedding == null || entry.embedding!!.isEmpty()) {
                val vec = embedder.embed(entry.content)
                if (vec != null) {
                    store.insert(entry.copy(embedding = vec, embeddingModel = embedder.modelId))
                }
            }
        }

        // 2. Dedupe near-duplicates and decay stale low-importance items
        val refreshed = store.listAll()
        val maint = MemoryMaintenance.dedupeAndDecay(refreshed, embedder = embedder)
        maint.updatedEntries.forEach { store.insert(it) }
        val toDelete = (maint.mergedIdsToDelete + maint.decayedIdsToDelete).distinct()
        if (toDelete.isNotEmpty()) {
            store.deleteMany(toDelete)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "miria_memory_embedding_backfill"

        fun enqueue(context: Context) {
            runCatching {
                val req = OneTimeWorkRequestBuilder<MemoryEmbeddingBackfillWorker>().build()
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, req)
            }
        }
    }
}
