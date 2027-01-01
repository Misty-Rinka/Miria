package io.github.mistyrinka.miria.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mistyrinka.miria.core.model.BrowserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.browserDataStore by preferencesDataStore(name = "miria_browser")

class BrowserPreferences(context: Context) {
    private val store = context.applicationContext.browserDataStore
    private val key = stringPreferencesKey("browser_settings_json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val settingsFlow: Flow<BrowserSettings> = store.data.map { prefs ->
        prefs[key]?.let { raw ->
            runCatching { json.decodeFromString<BrowserSettings>(raw) }.getOrNull()
        } ?: BrowserSettings()
    }

    suspend fun currentSettings(): BrowserSettings = settingsFlow.first()

    suspend fun update(transform: (BrowserSettings) -> BrowserSettings): BrowserSettings {
        var result = BrowserSettings()
        store.edit { prefs ->
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<BrowserSettings>(raw) }.getOrNull()
            } ?: BrowserSettings()
            result = transform(current)
            prefs[key] = json.encodeToString(result)
        }
        return result
    }
}
