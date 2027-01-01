package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.mistyrinka.miria.core.model.ProactiveLogEntry
import io.github.mistyrinka.miria.core.model.ProactiveStatus
import io.github.mistyrinka.miria.core.model.ProactiveType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val text: String,
    val toolSummary: String?,
    val createdAtMs: Long
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val content: String,
    val kind: String,
    val source: String,
    val importance: Int,
    val createdAtMs: Long,
    val embeddingBlob: ByteArray? = null
)

@Fts4(contentEntity = MemoryEntity::class)
@Entity(tableName = "memories_fts")
data class MemoryFtsEntity(
    val content: String
)

@Entity(
    tableName = "proactive_log",
    indices = [
        Index(value = ["dedupeKey"]),
        Index(value = ["sentAtMs"])
    ]
)
data class ProactiveLogEntity(
    @PrimaryKey val id: String,
    val type: String,
    val dedupeKey: String,
    val preview: String,
    val scheduledAtMs: Long,
    val sentAtMs: Long,
    val messageId: String?,
    val conversationId: String?,
    val generatedByLlm: Boolean,
    val status: String,
    val skipReason: String?
)

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAtMs DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY updatedAtMs DESC")
    suspend fun listConversations(): List<ConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(entity: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAtMs ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAtMs ASC")
    suspend fun getMessages(conversationId: String): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: MessageEntity)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    @Query("SELECT id FROM conversations ORDER BY createdAtMs ASC, rowid ASC LIMIT 1")
    suspend fun firstConversationId(): String?

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversation(id: String): ConversationEntity?

    @Query("SELECT * FROM messages ORDER BY createdAtMs ASC, rowid ASC")
    fun observeAllMessages(): Flow<List<MessageEntity>>

    @Query("DELETE FROM messages WHERE id = :messageId AND conversationId = :conversationId")
    suspend fun deleteMessage(conversationId: String, messageId: String)

    @Query("DELETE FROM messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM conversations")
    suspend fun deleteAllConversations()

    @Transaction
    suspend fun deleteConversationAndMessages(id: String) {
        deleteMessagesForConversation(id)
        deleteConversation(id)
    }

    @Transaction
    suspend fun clearAllConversations() {
        deleteAllMessages()
        deleteAllConversations()
    }
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY importance DESC, createdAtMs DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY importance DESC, createdAtMs DESC")
    suspend fun listAll(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM memories")
    suspend fun clearAll()

    @Query(
        """
        SELECT memories.* FROM memories
        JOIN memories_fts ON memories.rowid = memories_fts.rowid
        WHERE memories_fts MATCH :ftsQuery
        ORDER BY memories.importance DESC, memories.createdAtMs DESC
        LIMIT :limit
        """
    )
    suspend fun searchFts(ftsQuery: String, limit: Int): List<MemoryEntity>
}

@Entity(tableName = "usage_records")
data class UsageRecordEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val providerId: String,
    val providerName: String,
    val model: String,
    val promptTokens: Int,
    val completionTokens: Int,
    val totalTokens: Int,
    val estimated: Boolean
)

@Dao
interface UsageDao {
    @Query("SELECT * FROM usage_records ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<UsageRecordEntity>>

    @Query("SELECT COALESCE(SUM(totalTokens), 0) FROM usage_records WHERE timestampMs >= :sinceMs AND providerName LIKE '%Proactive%'")
    suspend fun proactiveTokensSince(sinceMs: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: UsageRecordEntity)

    @Query("DELETE FROM usage_records")
    suspend fun clearAll()
}

@Dao
interface ProactiveLogDao {
    @Query("SELECT * FROM proactive_log ORDER BY sentAtMs DESC, scheduledAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<ProactiveLogEntity>>

    @Query("SELECT * FROM proactive_log WHERE sentAtMs >= :sinceMs ORDER BY sentAtMs DESC")
    suspend fun listSince(sinceMs: Long): List<ProactiveLogEntity>

    @Query("SELECT * FROM proactive_log WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProactiveLogEntity?

    @Query("SELECT * FROM proactive_log WHERE status IN ('SENT','OPENED','REPLIED','DISMISSED','SNOOZED','THROTTLED') ORDER BY sentAtMs DESC LIMIT :limit")
    suspend fun recentSent(limit: Int = 6): List<ProactiveLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ProactiveLogEntity)

    @Query("UPDATE proactive_log SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE proactive_log SET status = :status WHERE messageId = :messageId")
    suspend fun updateStatusByMessageId(messageId: String, status: String)

    @Query("DELETE FROM proactive_log")
    suspend fun clearAll()
}

class ProactiveLogRepository(private val dao: ProactiveLogDao) {
    fun observeRecent(limit: Int = 40): Flow<List<ProactiveLogEntry>> =
        dao.observeRecent(limit).map { list -> list.map { it.toModel() } }

    suspend fun listSince(sinceMs: Long): List<ProactiveLogEntry> =
        dao.listSince(sinceMs).map { it.toModel() }

    suspend fun getById(id: String): ProactiveLogEntry? =
        dao.getById(id)?.toModel()

    suspend fun recentSentPreviews(limit: Int = 6): List<String> =
        dao.recentSent(limit).map { it.preview }.filter { it.isNotBlank() }

    suspend fun insert(entry: ProactiveLogEntry) {
        dao.insert(entry.toEntity())
    }

    suspend fun updateStatus(id: String, status: ProactiveStatus) {
        dao.updateStatus(id, status.name)
    }

    suspend fun updateStatusByMessageId(messageId: String, status: ProactiveStatus) {
        dao.updateStatusByMessageId(messageId, status.name)
    }

    suspend fun clearAll() = dao.clearAll()

    private fun ProactiveLogEntity.toModel(): ProactiveLogEntry = ProactiveLogEntry(
        id = id,
        type = runCatching { ProactiveType.valueOf(type) }.getOrDefault(ProactiveType.MORNING_BRIEF),
        dedupeKey = dedupeKey,
        preview = preview,
        scheduledAtMs = scheduledAtMs,
        sentAtMs = sentAtMs,
        messageId = messageId,
        conversationId = conversationId,
        generatedByLlm = generatedByLlm,
        status = runCatching { ProactiveStatus.valueOf(status) }.getOrDefault(ProactiveStatus.SENT),
        skipReason = skipReason
    )

    private fun ProactiveLogEntry.toEntity(): ProactiveLogEntity = ProactiveLogEntity(
        id = id,
        type = type.name,
        dedupeKey = dedupeKey,
        preview = preview,
        scheduledAtMs = scheduledAtMs,
        sentAtMs = sentAtMs,
        messageId = messageId,
        conversationId = conversationId,
        generatedByLlm = generatedByLlm,
        status = status.name,
        skipReason = skipReason
    )
}

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        MemoryFtsEntity::class,
        UsageRecordEntity::class,
        ProactiveLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MiriaDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun memoryDao(): MemoryDao
    abstract fun usageDao(): UsageDao
    abstract fun proactiveLogDao(): ProactiveLogDao

    companion object {
        @Volatile
        private var INSTANCE: MiriaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `usage_records` (
                        `id` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `model` TEXT NOT NULL,
                        `promptTokens` INTEGER NOT NULL,
                        `completionTokens` INTEGER NOT NULL,
                        `totalTokens` INTEGER NOT NULL,
                        `estimated` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `proactive_log` (
                        `id` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `dedupeKey` TEXT NOT NULL,
                        `preview` TEXT NOT NULL,
                        `scheduledAtMs` INTEGER NOT NULL,
                        `sentAtMs` INTEGER NOT NULL,
                        `messageId` TEXT,
                        `conversationId` TEXT,
                        `generatedByLlm` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `skipReason` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_proactive_log_dedupeKey` ON `proactive_log` (`dedupeKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_proactive_log_sentAtMs` ON `proactive_log` (`sentAtMs`)")
            }
        }

        fun getInstance(context: Context): MiriaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MiriaDatabase::class.java,
                    "miria_app.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
    }
}
