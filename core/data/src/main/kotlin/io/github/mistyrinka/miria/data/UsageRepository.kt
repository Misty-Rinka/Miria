package io.github.mistyrinka.miria.data

import io.github.mistyrinka.miria.core.model.USAGE_KIND_CHAT
import io.github.mistyrinka.miria.core.model.UsageRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class UsageRepository(private val dao: UsageDao) {
    fun observeAll(): Flow<List<UsageRecord>> = dao.observeAll().map { list ->
        list.map {
            UsageRecord(
                id = it.id,
                timestampMs = it.timestampMs,
                providerId = it.providerId,
                providerName = it.providerName,
                model = it.model,
                promptTokens = it.promptTokens,
                completionTokens = it.completionTokens,
                totalTokens = it.totalTokens,
                estimated = it.estimated,
                savedTokens = it.savedTokens,
                requestKind = it.requestKind
            )
        }
    }

    suspend fun record(
        providerId: String,
        providerName: String,
        model: String,
        promptTokens: Int,
        completionTokens: Int,
        totalTokens: Int,
        estimated: Boolean,
        timestampMs: Long = System.currentTimeMillis(),
        savedTokens: Int = 0,
        requestKind: String = USAGE_KIND_CHAT
    ) {
        dao.insert(
            UsageRecordEntity(
                id = UUID.randomUUID().toString(),
                timestampMs = timestampMs,
                providerId = providerId,
                providerName = providerName,
                model = model,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                totalTokens = totalTokens,
                estimated = estimated,
                savedTokens = savedTokens.coerceAtLeast(0),
                requestKind = requestKind
            )
        )
    }

    suspend fun proactiveTokensSince(sinceMs: Long): Int = dao.proactiveTokensSince(sinceMs)

    suspend fun clearAll() = dao.clearAll()
}
