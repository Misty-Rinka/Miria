package io.github.mistyrinka.miria.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.sql.DriverManager

class MigrationPreservationTest {
    @Test
    fun v1ToV2KeepsConversationsMessagesAndMemories() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                st.execute("CREATE TABLE conversations (id TEXT NOT NULL, title TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE messages (id TEXT NOT NULL, conversationId TEXT NOT NULL, role TEXT NOT NULL, text TEXT NOT NULL, toolSummary TEXT, createdAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE memories (id TEXT NOT NULL, content TEXT NOT NULL, kind TEXT NOT NULL, source TEXT NOT NULL, importance INTEGER NOT NULL, createdAtMs INTEGER NOT NULL, embeddingBlob BLOB, PRIMARY KEY(id))")
                st.execute("INSERT INTO conversations VALUES ('c1', 'Hello', 1, 2)")
                st.execute("INSERT INTO messages VALUES ('m1', 'c1', 'USER', '記得我', NULL, 3)")
                st.execute("INSERT INTO messages VALUES ('m2', 'c1', 'ASSISTANT', '好的', 'tool', 4)")
                st.execute("INSERT INTO memories VALUES ('mem1', 'likes tea', 'CORE_FACT', 'chat', 1, 5, NULL)")

                st.execute(
                    """
                    CREATE TABLE IF NOT EXISTS usage_records (
                        id TEXT NOT NULL,
                        timestampMs INTEGER NOT NULL,
                        providerId TEXT NOT NULL,
                        providerName TEXT NOT NULL,
                        model TEXT NOT NULL,
                        promptTokens INTEGER NOT NULL,
                        completionTokens INTEGER NOT NULL,
                        totalTokens INTEGER NOT NULL,
                        estimated INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )

                fun count(table: String): Int = st.executeQuery("SELECT COUNT(*) FROM $table").use { rs ->
                    rs.next(); rs.getInt(1)
                }
                assertEquals(1, count("conversations"))
                assertEquals(2, count("messages"))
                assertEquals(1, count("memories"))
                assertEquals(0, count("usage_records"))

                val cols = mutableListOf<String>()
                st.executeQuery("PRAGMA table_info(usage_records)").use { rs ->
                    while (rs.next()) cols += rs.getString("name") + ":" + rs.getString("type") + ":" + rs.getInt("notnull")
                }
                assertTrue(cols.contains("id:TEXT:1"))
                assertTrue(cols.contains("estimated:INTEGER:1"))
                assertTrue(cols.contains("timestampMs:INTEGER:1"))
            }
        }
    }

    @Test
    fun v2ToV3KeepsExistingDataAndCreatesProactiveLog() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                st.execute("CREATE TABLE conversations (id TEXT NOT NULL, title TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE messages (id TEXT NOT NULL, conversationId TEXT NOT NULL, role TEXT NOT NULL, text TEXT NOT NULL, createdAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE memories (id TEXT NOT NULL, kind TEXT NOT NULL, content TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE usage_records (id TEXT NOT NULL, timestampMs INTEGER NOT NULL, providerId TEXT NOT NULL, providerName TEXT NOT NULL, model TEXT NOT NULL, promptTokens INTEGER NOT NULL, completionTokens INTEGER NOT NULL, totalTokens INTEGER NOT NULL, estimated INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("INSERT INTO conversations VALUES ('c1', 'Main', 100, 200)")
                st.execute("INSERT INTO messages VALUES ('m1', 'c1', 'USER', 'hello', 100)")
                st.execute("INSERT INTO memories VALUES ('mem1', 'FACT', 'Birthday Jan 3', 100, 100)")
                st.execute("INSERT INTO usage_records VALUES ('u1', 100, 'p1', 'OpenAI', 'gpt-4o', 10, 20, 30, 0)")
                st.execute("CREATE TABLE IF NOT EXISTS proactive_log (id TEXT NOT NULL, type TEXT NOT NULL, dedupeKey TEXT NOT NULL, messageText TEXT NOT NULL, sentAtMs INTEGER NOT NULL, status TEXT NOT NULL, messageId TEXT, PRIMARY KEY(id))")
                st.execute("CREATE INDEX IF NOT EXISTS index_proactive_log_sentAtMs ON proactive_log(sentAtMs)")
                st.execute("CREATE INDEX IF NOT EXISTS index_proactive_log_type_sentAtMs ON proactive_log(type, sentAtMs)")
                st.execute("CREATE INDEX IF NOT EXISTS index_proactive_log_dedupeKey ON proactive_log(dedupeKey)")
                fun count(table: String): Int = st.executeQuery("SELECT COUNT(*) FROM " + table).use { rs -> rs.next(); rs.getInt(1) }
                assertEquals(1, count("conversations"))
                assertEquals(1, count("messages"))
                assertEquals(1, count("memories"))
                assertEquals(1, count("usage_records"))
                assertEquals(0, count("proactive_log"))
                val cols = mutableListOf<String>()
                st.executeQuery("PRAGMA table_info(proactive_log)").use { rs ->
                    while (rs.next()) cols += rs.getString("name") + ":" + rs.getString("type") + ":" + rs.getInt("notnull")
                }
                assertTrue(cols.contains("id:TEXT:1"))
                assertTrue(cols.contains("type:TEXT:1"))
                assertTrue(cols.contains("dedupeKey:TEXT:1"))
                assertTrue(cols.contains("sentAtMs:INTEGER:1"))
                assertTrue(cols.contains("status:TEXT:1"))
                assertTrue(cols.contains("messageId:TEXT:0"))
            }
        }
    }

    @Test
    fun v3ToV4KeepsExistingDataAndCreatesTodos() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                st.execute("CREATE TABLE conversations (id TEXT NOT NULL, title TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE messages (id TEXT NOT NULL, conversationId TEXT NOT NULL, role TEXT NOT NULL, text TEXT NOT NULL, createdAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE memories (id TEXT NOT NULL, kind TEXT NOT NULL, content TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE usage_records (id TEXT NOT NULL, timestampMs INTEGER NOT NULL, providerId TEXT NOT NULL, providerName TEXT NOT NULL, model TEXT NOT NULL, promptTokens INTEGER NOT NULL, completionTokens INTEGER NOT NULL, totalTokens INTEGER NOT NULL, estimated INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE proactive_log (id TEXT NOT NULL, type TEXT NOT NULL, dedupeKey TEXT NOT NULL, preview TEXT NOT NULL, scheduledAtMs INTEGER NOT NULL, sentAtMs INTEGER NOT NULL, messageId TEXT, conversationId TEXT, generatedByLlm INTEGER NOT NULL, status TEXT NOT NULL, skipReason TEXT, PRIMARY KEY(id))")
                st.execute("INSERT INTO conversations VALUES ('c1', 'Main', 100, 200)")
                st.execute("INSERT INTO messages VALUES ('m1', 'c1', 'USER', 'hello', 100)")
                st.execute("INSERT INTO memories VALUES ('mem1', 'CORE_FACT', 'Birthday Jan 3', 100, 100)")
                st.execute("INSERT INTO usage_records VALUES ('u1', 100, 'p1', 'OpenAI', 'gpt-4o', 10, 20, 30, 0)")
                st.execute("INSERT INTO proactive_log VALUES ('pl1', 'MORNING_BRIEF', 'morning:2027-01-02', 'hi', 100, 100, 'm1', 'c1', 0, 'SENT', NULL)")

                // Execute MIGRATION_3_4 SQL
                st.execute("CREATE TABLE IF NOT EXISTS todos (id TEXT NOT NULL, title TEXT NOT NULL, dueAtMs INTEGER, notes TEXT NOT NULL, isDone INTEGER NOT NULL, completedAtMs INTEGER, createdAtMs INTEGER NOT NULL, sourceConversationId TEXT, explicitTime INTEGER NOT NULL, reminderSent INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE INDEX IF NOT EXISTS index_todos_isDone_dueAtMs ON todos (isDone, dueAtMs)")
                st.execute("CREATE INDEX IF NOT EXISTS index_todos_reminderSent_dueAtMs ON todos (reminderSent, dueAtMs)")

                fun count(table: String): Int = st.executeQuery("SELECT COUNT(*) FROM " + table).use { rs -> rs.next(); rs.getInt(1) }
                assertEquals(1, count("conversations"))
                assertEquals(1, count("messages"))
                assertEquals(1, count("memories"))
                assertEquals(1, count("usage_records"))
                assertEquals(1, count("proactive_log"))
                assertEquals(0, count("todos"))

                val cols = mutableListOf<String>()
                st.executeQuery("PRAGMA table_info(todos)").use { rs ->
                    while (rs.next()) cols += rs.getString("name") + ":" + rs.getString("type") + ":" + rs.getInt("notnull")
                }
                assertTrue(cols.contains("id:TEXT:1"))
                assertTrue(cols.contains("title:TEXT:1"))
                assertTrue(cols.contains("dueAtMs:INTEGER:0"))
                assertTrue(cols.contains("isDone:INTEGER:1"))
                assertTrue(cols.contains("explicitTime:INTEGER:1"))
                assertTrue(cols.contains("reminderSent:INTEGER:1"))
            }
        }
    }

    @Test
    fun v4ToV5KeepsExistingDataAndCreatesCapturedNotifications() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                st.execute("CREATE TABLE conversations (id TEXT NOT NULL, title TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE messages (id TEXT NOT NULL, conversationId TEXT NOT NULL, role TEXT NOT NULL, text TEXT NOT NULL, createdAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE memories (id TEXT NOT NULL, kind TEXT NOT NULL, content TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE usage_records (id TEXT NOT NULL, timestampMs INTEGER NOT NULL, providerId TEXT NOT NULL, providerName TEXT NOT NULL, model TEXT NOT NULL, promptTokens INTEGER NOT NULL, completionTokens INTEGER NOT NULL, totalTokens INTEGER NOT NULL, estimated INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("CREATE TABLE proactive_log (id TEXT NOT NULL, type TEXT NOT NULL, dedupeKey TEXT NOT NULL, preview TEXT NOT NULL, scheduledAtMs INTEGER NOT NULL, sentAtMs INTEGER NOT NULL, messageId TEXT, conversationId TEXT, generatedByLlm INTEGER NOT NULL, status TEXT NOT NULL, skipReason TEXT, PRIMARY KEY(id))")
                st.execute("CREATE TABLE todos (id TEXT NOT NULL, title TEXT NOT NULL, dueAtMs INTEGER, notes TEXT NOT NULL, isDone INTEGER NOT NULL, completedAtMs INTEGER, createdAtMs INTEGER NOT NULL, sourceConversationId TEXT, explicitTime INTEGER NOT NULL, reminderSent INTEGER NOT NULL, PRIMARY KEY(id))")
                st.execute("INSERT INTO conversations VALUES ('c1', 'Main', 100, 200)")
                st.execute("INSERT INTO todos VALUES ('t1', '交房租', 300, '', 0, NULL, 100, 'c1', 1, 0)")

                // Execute MIGRATION_4_5 SQL
                st.execute("CREATE TABLE IF NOT EXISTS captured_notifications (id TEXT NOT NULL, packageName TEXT NOT NULL, appLabel TEXT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, postedAtMs INTEGER NOT NULL, category TEXT NOT NULL, extractedHint TEXT, PRIMARY KEY(id))")
                st.execute("CREATE INDEX IF NOT EXISTS index_captured_notifications_postedAtMs ON captured_notifications (postedAtMs)")
                st.execute("CREATE INDEX IF NOT EXISTS index_captured_notifications_packageName_postedAtMs ON captured_notifications (packageName, postedAtMs)")

                fun count(table: String): Int = st.executeQuery("SELECT COUNT(*) FROM " + table).use { rs -> rs.next(); rs.getInt(1) }
                assertEquals(1, count("conversations"))
                assertEquals(1, count("todos"))
                assertEquals(0, count("captured_notifications"))

                val cols = mutableListOf<String>()
                st.executeQuery("PRAGMA table_info(captured_notifications)").use { rs ->
                    while (rs.next()) cols += rs.getString("name") + ":" + rs.getString("type") + ":" + rs.getInt("notnull")
                }
                assertTrue(cols.contains("id:TEXT:1"))
                assertTrue(cols.contains("packageName:TEXT:1"))
                assertTrue(cols.contains("postedAtMs:INTEGER:1"))
                assertTrue(cols.contains("extractedHint:TEXT:0"))
            }
        }
    }
}
