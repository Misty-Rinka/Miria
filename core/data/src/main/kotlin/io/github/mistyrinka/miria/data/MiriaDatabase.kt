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
import io.github.mistyrinka.miria.core.model.CapturedNotification
import io.github.mistyrinka.miria.core.model.NotificationCategory
import io.github.mistyrinka.miria.core.model.TodoItem
import java.util.UUID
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
    val embeddingBlob: ByteArray? = null,
    val lastUsedAtMs: Long = 0L,
    val pinned: Boolean = false,
    val sourceConversationId: String? = null,
    val embeddingModel: String? = null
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
    @Query("SELECT * FROM memories ORDER BY pinned DESC, importance DESC, createdAtMs DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY importance DESC, createdAtMs DESC")
    suspend fun listAll(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM memories WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("UPDATE memories SET lastUsedAtMs = :nowMs WHERE id IN (:ids)")
    suspend fun markUsed(ids: List<String>, nowMs: Long)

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
    val estimated: Boolean,
    val savedTokens: Int = 0,
    val requestKind: String = "CHAT"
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


@Entity(
    tableName = "todos",
    indices = [
        Index(value = ["isDone", "dueAtMs"]),
        Index(value = ["reminderSent", "dueAtMs"])
    ]
)
data class TodoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dueAtMs: Long?,
    val notes: String,
    val isDone: Boolean,
    val completedAtMs: Long?,
    val createdAtMs: Long,
    val sourceConversationId: String?,
    val explicitTime: Boolean,
    val reminderSent: Boolean
)

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY isDone ASC, CASE WHEN dueAtMs IS NULL THEN 1 ELSE 0 END ASC, dueAtMs ASC, createdAtMs DESC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE isDone = 0 ORDER BY CASE WHEN dueAtMs IS NULL THEN 1 ELSE 0 END ASC, dueAtMs ASC, createdAtMs DESC")
    fun observeOpen(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE isDone = 0 ORDER BY CASE WHEN dueAtMs IS NULL THEN 1 ELSE 0 END ASC, dueAtMs ASC, createdAtMs DESC")
    suspend fun listOpen(): List<TodoEntity>

    @Query("SELECT * FROM todos ORDER BY isDone ASC, CASE WHEN dueAtMs IS NULL THEN 1 ELSE 0 END ASC, dueAtMs ASC, createdAtMs DESC")
    suspend fun listAll(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE isDone = 0 AND reminderSent = 0 AND dueAtMs IS NOT NULL AND dueAtMs <= :nowMs ORDER BY dueAtMs ASC")
    suspend fun listDueReminders(nowMs: Long): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TodoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TodoEntity)

    @Query("UPDATE todos SET isDone = :done, completedAtMs = :completedAtMs WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean, completedAtMs: Long?)

    @Query("UPDATE todos SET reminderSent = 1 WHERE id = :id")
    suspend fun markReminderSent(id: String)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteById(id: String)
}

class TodoRepository(private val dao: TodoDao) {
    fun observeAll(): Flow<List<TodoItem>> = dao.observeAll().map { it.map { e -> e.toModel() } }
    fun observeOpen(): Flow<List<TodoItem>> = dao.observeOpen().map { it.map { e -> e.toModel() } }
    suspend fun listOpen(): List<TodoItem> = dao.listOpen().map { it.toModel() }
    suspend fun listAll(): List<TodoItem> = dao.listAll().map { it.toModel() }
    suspend fun listDueReminders(nowMs: Long): List<TodoItem> = dao.listDueReminders(nowMs).map { it.toModel() }
    suspend fun getById(id: String): TodoItem? = dao.getById(id)?.toModel()

    suspend fun add(
        title: String,
        dueAtMs: Long? = null,
        notes: String = "",
        sourceConversationId: String? = null,
        explicitTime: Boolean = false
    ): TodoItem {
        val now = System.currentTimeMillis()
        val item = TodoItem(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            dueAtMs = dueAtMs,
            notes = notes.trim(),
            isDone = false,
            completedAtMs = null,
            createdAtMs = now,
            sourceConversationId = sourceConversationId,
            explicitTime = explicitTime,
            reminderSent = false
        )
        dao.upsert(item.toEntity())
        return item
    }

    suspend fun setDone(id: String, done: Boolean) {
        dao.setDone(id, done, if (done) System.currentTimeMillis() else null)
    }

    suspend fun markReminderSent(id: String) {
        dao.markReminderSent(id)
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }

    suspend fun findMatchingOpen(queryOrId: String): TodoItem? {
        val trimmed = queryOrId.trim()
        if (trimmed.isEmpty()) return null
        dao.getById(trimmed)?.let { return it.toModel() }
        val open = listOpen()
        return open.firstOrNull { it.title.equals(trimmed, ignoreCase = true) }
            ?: open.firstOrNull { it.title.contains(trimmed, ignoreCase = true) }
            ?: open.firstOrNull { trimmed.contains(it.title, ignoreCase = true) }
    }

    private fun TodoEntity.toModel() = TodoItem(
        id = id,
        title = title,
        dueAtMs = dueAtMs,
        notes = notes,
        isDone = isDone,
        completedAtMs = completedAtMs,
        createdAtMs = createdAtMs,
        sourceConversationId = sourceConversationId,
        explicitTime = explicitTime,
        reminderSent = reminderSent
    )

    private fun TodoItem.toEntity() = TodoEntity(
        id = id,
        title = title,
        dueAtMs = dueAtMs,
        notes = notes,
        isDone = isDone,
        completedAtMs = completedAtMs,
        createdAtMs = createdAtMs,
        sourceConversationId = sourceConversationId,
        explicitTime = explicitTime,
        reminderSent = reminderSent
    )
}


@Entity(
    tableName = "captured_notifications",
    indices = [
        Index(value = ["postedAtMs"]),
        Index(value = ["packageName", "postedAtMs"])
    ]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val postedAtMs: Long,
    val category: String,
    val extractedHint: String?
)

@Dao
interface NotificationDao {
    @Query("SELECT * FROM captured_notifications ORDER BY postedAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM captured_notifications WHERE postedAtMs >= :sinceMs ORDER BY postedAtMs DESC LIMIT :limit")
    suspend fun listSince(sinceMs: Long, limit: Int = 50): List<NotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NotificationEntity)

    @Query("DELETE FROM captured_notifications WHERE postedAtMs < :cutoffMs")
    suspend fun pruneOlderThan(cutoffMs: Long)

    @Query("DELETE FROM captured_notifications")
    suspend fun clearAll()
}

class NotificationRepository(private val dao: NotificationDao) {
    fun observeRecent(limit: Int = 50): Flow<List<CapturedNotification>> =
        dao.observeRecent(limit).map { list -> list.map { it.toModel() } }

    suspend fun listRecent(appQuery: String?, sinceMs: Long, limit: Int = 40): List<CapturedNotification> {
        val all = dao.listSince(sinceMs, limit * 2).map { it.toModel() }
        val filtered = if (appQuery.isNullOrBlank()) all else {
            val q = appQuery.trim().lowercase()
            all.filter { it.appLabel.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
        }
        return filtered.take(limit)
    }

    suspend fun insert(item: CapturedNotification) {
        dao.insert(item.toEntity())
    }

    suspend fun pruneOlderThan(cutoffMs: Long) {
        dao.pruneOlderThan(cutoffMs)
    }

    suspend fun clearAll() = dao.clearAll()

    private fun NotificationEntity.toModel() = CapturedNotification(
        id = id,
        packageName = packageName,
        appLabel = appLabel,
        title = title,
        body = body,
        postedAtMs = postedAtMs,
        category = runCatching { NotificationCategory.valueOf(category) }.getOrDefault(NotificationCategory.OTHER),
        extractedHint = extractedHint
    )

    private fun CapturedNotification.toEntity() = NotificationEntity(
        id = id,
        packageName = packageName,
        appLabel = appLabel,
        title = title,
        body = body,
        postedAtMs = postedAtMs,
        category = category.name,
        extractedHint = extractedHint
    )
}

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        MemoryFtsEntity::class,
        UsageRecordEntity::class,
        ProactiveLogEntity::class,
        TodoEntity::class,
        NotificationEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class MiriaDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun memoryDao(): MemoryDao
    abstract fun usageDao(): UsageDao
    abstract fun proactiveLogDao(): ProactiveLogDao
    abstract fun todoDao(): TodoDao
    abstract fun notificationDao(): NotificationDao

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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `todos` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `dueAtMs` INTEGER,
                        `notes` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `completedAtMs` INTEGER,
                        `createdAtMs` INTEGER NOT NULL,
                        `sourceConversationId` TEXT,
                        `explicitTime` INTEGER NOT NULL,
                        `reminderSent` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_isDone_dueAtMs` ON `todos` (`isDone`, `dueAtMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_reminderSent_dueAtMs` ON `todos` (`reminderSent`, `dueAtMs`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `captured_notifications` (
                        `id` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appLabel` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `postedAtMs` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `extractedHint` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_captured_notifications_postedAtMs` ON `captured_notifications` (`postedAtMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_captured_notifications_packageName_postedAtMs` ON `captured_notifications` (`packageName`, `postedAtMs`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memories ADD COLUMN lastUsedAtMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE memories ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE memories ADD COLUMN sourceConversationId TEXT")
                db.execSQL("ALTER TABLE memories ADD COLUMN embeddingModel TEXT")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usage_records ADD COLUMN savedTokens INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE usage_records ADD COLUMN requestKind TEXT NOT NULL DEFAULT 'CHAT'")
            }
        }

        fun getInstance(context: Context): MiriaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MiriaDatabase::class.java,
                    "miria_app.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build().also { INSTANCE = it }
            }
    }
}
