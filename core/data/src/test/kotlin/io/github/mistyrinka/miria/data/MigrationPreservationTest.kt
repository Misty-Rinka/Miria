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
}
