package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.McpServerConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.mcpDataStore by preferencesDataStore(name = "miria_mcp")

/** Stores non-secret MCP server metadata; bearer/header/OAuth tokens live exclusively in SecureKeyVault (Android Keystore). */
class McpPreferences(context: Context) {
    private val store = context.applicationContext.mcpDataStore
    private val key = stringPreferencesKey("mcp_servers_json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val serversFlow: Flow<List<McpServerConfig>> = store.data.map { prefs ->
        prefs[key]?.let { raw ->
            runCatching { json.decodeFromString<List<McpServerConfig>>(raw) }.getOrNull()
        } ?: emptyList()
    }

    suspend fun currentServers(): List<McpServerConfig> = serversFlow.first()

    suspend fun updateServers(transform: (List<McpServerConfig>) -> List<McpServerConfig>): List<McpServerConfig> {
        var result: List<McpServerConfig> = emptyList()
        store.edit { prefs ->
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<List<McpServerConfig>>(raw) }.getOrNull()
            } ?: emptyList()
            result = transform(current)
            prefs[key] = json.encodeToString(result)
        }
        return result
    }

    companion object {
        fun vaultKey(serverId: String): String = "mcp_auth_$serverId"
    }
}
